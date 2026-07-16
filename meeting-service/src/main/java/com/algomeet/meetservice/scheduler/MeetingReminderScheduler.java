package com.algomeet.meetservice.scheduler;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.algomeet.meetservice.model.Meeting;
import com.algomeet.meetservice.repository.MeetingRepository;
import com.algomeet.notificationservice.dto.Notification;
import com.algomeet.notificationservice.enums.NotificationType;
import com.algomeet.notificationservice.enums.ReceiverGroup;
import com.algomeet.notificationservice.service.NotificationService;

/**
 * Fires MEETING_REMINDER notifications for meetings starting within the
 * next minute. This is deliberately scoped to reminders only -- it does
 * not touch meeting expiry/cleanup, which is a separate concern.
 *
 * Doesn't do multi-tenant discovery (no control-service exists in this
 * deployment); this product is effectively single-tenant, so it just
 * processes tenant 0.
 */
@Component
@ConditionalOnProperty(name = "algomeet.meetingReminderScheduler.enabled", havingValue = "true")
public class MeetingReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(MeetingReminderScheduler.class);
    private static final String LOCK_KEY = "meeting:meeting-reminder-scheduler-locked";

    @Autowired
    private MeetingRepository meetingRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private RedisTemplate<String, Boolean> redisTemplate;

    @Scheduled(fixedRate = 60000)
    public void processMeetingReminders() {
        // Cross-instance lock so only one replica sends reminders per tick.
        if (!Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(LOCK_KEY, Boolean.TRUE, Duration.ofSeconds(30)))) {
            return;
        }

        try {
            Instant now = Instant.now();
            List<Meeting> meetings = meetingRepository.findMeetingsByReminderTimeBetween(now, now.plusSeconds(60));

            if (meetings.isEmpty()) {
                return;
            }

            log.info("[MEETING REMINDER] {} meeting(s) starting soon", meetings.size());

            for (Meeting meeting : meetings) {
                try {
                    Notification notif = Notification.builder()
                            .type(NotificationType.MEETING_REMINDER)
                            .receiverGroup(ReceiverGroup.MEETING_PARTICIPANTS)
                            .receiverGroupRefId(meeting.getId())
                            .title("Meeting reminder")
                            .body("Your meeting starts in " + meeting.getReminderMinutes() + " minutes")
                            .data(Map.of("meetingId", meeting.getId()))
                            .tenantId(0)
                            .deliveryAckRequired(true)
                            .build();
                    notificationService.sendPush(notif);
                } catch (Exception ex) {
                    log.error("[MEETING REMINDER] Failed to send reminder for meetingId={}: {}",
                            meeting.getId(), ex.getMessage(), ex);
                }
            }
        } finally {
            redisTemplate.delete(LOCK_KEY);
        }
    }
}
