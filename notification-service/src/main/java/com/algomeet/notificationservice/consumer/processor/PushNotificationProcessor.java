package com.algomeet.notificationservice.consumer.processor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.algomeet.notificationservice.service.FcmSenderService;
import com.algomeet.notificationservice.service.PresenceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import com.algomeet.notificationservice.consumer.receiver.processor.ReceiverGroupProcessor;
import com.algomeet.notificationservice.consumer.receiver.processor.ReceiverGroupProcessorProvider;
import com.algomeet.notificationservice.dto.NotificationDto;
import com.algomeet.notificationservice.dto.NotificationMessage;
import com.algomeet.notificationservice.dto.PublishPushMessageDto;
import com.algomeet.notificationservice.dto.UserDto;
import com.algomeet.notificationservice.enums.DeviceType;
import com.algomeet.notificationservice.model.Notification;
import com.algomeet.notificationservice.model.UserNotification;
import com.algomeet.notificationservice.publisher.PushMessagePublisher;
import com.algomeet.notificationservice.repository.UserNativeRepository;
import com.algomeet.notificationservice.repository.UserNotificationRepository;

import com.algomeet.notificationservice.util.NotificationMessageI18nUtil;
import com.algomeet.notificationservice.util.UserNotificationUtil;
import com.algomeet.notificationservice.websocket.handler.TextWebsocketHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class PushNotificationProcessor implements NotificationProcessor {
	@Autowired
	private UserNotificationRepository userNotificationRepository;

	@Autowired
	private UserNativeRepository userNativeRepository;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private ReceiverGroupProcessorProvider receiverGroupProcessorProvider;

	@Autowired
	private PresenceService presenceService;

	@Autowired
	private PushMessagePublisher pushMessagePublisher;

	@Autowired
	private FcmSenderService fcmSenderService;

	@Override
	public int getOrder() {
		return 1;
	}

	@Override
	public void doProcess(NotificationDto notification) {

		if (CollectionUtils.isEmpty(notification.getReceiverIds())
				&& Objects.isNull(notification.getReceiverGroup())) {
			return;
		}

		Set<UserDto> receiverList = new HashSet<>();

		// 1️⃣ Resolve direct receivers
		if (!CollectionUtils.isEmpty(notification.getReceiverIds())) {
			try {
				List<UserDto> users = getUserReceiverList(notification.getReceiverIds());
				if (!CollectionUtils.isEmpty(users)) {
					receiverList.addAll(users);
				}
			} catch (Exception ex) {
				log.error("Failed to resolve direct receivers for notification id={} type={}: {}",
						notification.getId(), notification.getType(), ex.getMessage(), ex);
			}
		}

		// 2️⃣ Resolve receiver groups
		List<ReceiverGroupProcessor> processors = receiverGroupProcessorProvider.getProcessors();
		for (ReceiverGroupProcessor processor : processors) {
			try {
				List<UserDto> userList = processor.getUserList(notification);
				if (!CollectionUtils.isEmpty(userList)) {
					receiverList.addAll(userList);
				}
			} catch (Exception ex) {
				log.error("Failed to resolve receiver group {} for notification id={} type={}: {}",
						processor.getClass().getSimpleName(), notification.getId(), notification.getType(),
						ex.getMessage(), ex);
			}
		}

		if (receiverList.isEmpty()) {
			log.warn("No receivers resolved for notification id={} type={}; nothing to deliver.",
					notification.getId(), notification.getType());
			return;
		}

		// 3️⃣ Process each resolved user
		for (UserDto userDto : receiverList) {
			try {

				// 🔴 PRESENCE CHECK (Notification Service responsibility)
				boolean isActive = presenceService.isUserActive(userDto.getUserKey());
				if (isActive) {
					log.debug("User {} is active. Suppressing push.", userDto.getUserKey());
					continue;
				}

				// 🔴 Deduplication check
				if (isUserNotificationExists(
						UUID.fromString(userDto.getUserKey()),
						notification.getId())) {
					continue;
				}

				// 🔴 Persist user notification (if required)
				UserNotification savedUserNotification =
						saveUserNotification(userDto.getUserKey(), notification);

				// 🔴 Add metadata (notificationId, type, deliveryAck)
				UserNotificationUtil.addNotificationCustomData(notification, savedUserNotification);

				// 🔴 Apply i18n
				NotificationMessageI18nUtil.i18n(notification, userDto.getLang());

				NotificationMessage notifMessage =
						NotificationMessage.getNotificationMessage(notification);

				String jsonMessage = objectMapper.writeValueAsString(
						new PublishPushMessageDto(userDto.getUserKey(), notifMessage)
				);

				// Redis pub/sub in case a session reconnects on another instance
				// right as this is processed (harmless no-op otherwise).
				pushMessagePublisher.publish(jsonMessage);

				// ✅ Real offline delivery: FCM covers Android, iOS, and Web
				// with a single API (iOS is bridged through APNs on Firebase's
				// side once an APNs key is configured in the Firebase console).
				sendFcmPush(userDto, notification);

			} catch (Exception ex) {
				log.error("Error sending notification to user {} : {}",
						userDto.getUserKey(), ex.getMessage(), ex);
			}
		}
	}


	private void sendFcmPush(UserDto userDto, NotificationDto notification) {
		if (!StringUtils.hasText(userDto.getDeviceToken())) {
			log.debug("No device token for offline user {}; cannot deliver FCM push.", userDto.getUserKey());
			return;
		}

		try {
			fcmSenderService.sendToToken(
					userDto.getDeviceToken(),
					notification.getTitle(),
					notification.getBody(),
					toStringMap(notification.getData())
			);
		} catch (Exception ex) {
			log.error("FCM push failed for user {} : {}", userDto.getUserKey(), ex.getMessage(), ex);
		}
	}

	private Map<String, String> toStringMap(Map<String, Object> data) {
		if (CollectionUtils.isEmpty(data)) {
			return Map.of();
		}
		Map<String, String> result = new LinkedHashMap<>();
		data.forEach((key, value) -> result.put(key, value == null ? null : String.valueOf(value)));
		return result;
	}

	public void pushMessage(String userKey, NotificationMessage notifMessage) {
		// Android devices or web clients
		Set<WebSocketSession> subcriberSessions = TextWebsocketHandler.getSessions()
				.get(userKey);

		if (!(CollectionUtils.isEmpty(subcriberSessions))) {
			for (WebSocketSession session : subcriberSessions) {
				send(session, notifMessage);
			}
		}
	}

	private void updateDeliveryStataus(boolean isDelivered, UserNotification userNotification) {
		if (Objects.isNull(userNotification)) {
			return;
		}

		if (isDelivered) {
			userNotification.setDelivered(true);
			userNotificationRepository.save(userNotification);
		}
	}

	private UserNotification saveUserNotification(String userKey, NotificationDto notificationDto) {
		if (Objects.isNull(notificationDto) || !(notificationDto.isDeliveryAckRequired())) {
			return null;
		}

		UserNotification userNotification = new UserNotification();
		userNotification.setUserKey(UUID.fromString(userKey));

		Notification notification = new Notification();
		notification.setId(notificationDto.getId());
		userNotification.setNotification(notification);

		UserNotification saved = userNotificationRepository.save(userNotification);

		return saved;
	}

	private boolean isUserNotificationExists(UUID userKey, UUID notificationId) {
		return !(CollectionUtils.isEmpty(userNotificationRepository
				.findByUserKeyAndNotification_Id(userKey, notificationId)));
	}

	private List<UserDto> getUserReceiverList(Set<String> rawReceiverList) {
		if (CollectionUtils.isEmpty(rawReceiverList)) {
			return List.of();
		}

		// Compatible for user name
		List<String> usernames = new ArrayList<String>();
		List<String> userKeys = new ArrayList<String>();

		for (String receiver : rawReceiverList) {
			try {
				UUID.fromString(receiver);
				userKeys.add(receiver);
			} catch (Exception ex) {
				usernames.add(receiver);
			}
		}

		List<UserDto> receiverList = new ArrayList<UserDto>();
		if (!CollectionUtils.isEmpty(userKeys)) {
			receiverList.addAll(userNativeRepository.getUsersByUserKeyList(rawReceiverList.stream().toList()));
		}

		if (!CollectionUtils.isEmpty(usernames)) {
			receiverList.addAll(userNativeRepository.getUsersByUsernameList(rawReceiverList.stream().toList()));
		}

		return receiverList;
	}

	private void send(WebSocketSession session, NotificationMessage notificationMessage) {
		try {
			ObjectWriter ow = objectMapper.writer().withDefaultPrettyPrinter();
			String jsonMessage = ow.writeValueAsString(notificationMessage);

			session.sendMessage(new TextMessage(jsonMessage));
		} catch (Exception ex) {
			log.error("Error sending notification {}", ex.getMessage(), ex);
		}
	}

}
