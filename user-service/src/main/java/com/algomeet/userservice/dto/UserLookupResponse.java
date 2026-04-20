package com.algomeet.userservice.dto;

import com.algomeet.userservice.model.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserLookupResponse {

    private UUID userKey;
    private String id;
    private String email;
    private String username;
    private String displayName;
    private String tenantId;
    private String role;
    private PersonalRoom personalRoom;

    public static UserLookupResponse from(User user) {
        return UserLookupResponse.builder()
                .userKey(user.getUserKey())
                .id(user.getId() == null ? null : user.getId().toString())
                .email(user.getEmail())
                .username(user.getUsername())
                .displayName(buildDisplayName(user))
                .tenantId(user.getTenantId() == null ? null : String.valueOf(user.getTenantId()))
                .role(user.getRole() == null ? null : user.getRole().getName())
                .personalRoom(PersonalRoom.from(user))
                .build();
    }

    private static String buildDisplayName(User user) {
        String first = safeTrim(user.getFirstName());
        String last = safeTrim(user.getLastName());

        if (first != null && last != null) {
            return first + " " + last;
        }
        if (first != null) {
            return first;
        }
        if (last != null) {
            return last;
        }
        return safeTrim(user.getUsername());
    }

    private static String safeTrim(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PersonalRoom {
        private String roomId;
        private String roomType;
        private String tenantId;
        private UUID ownerUserId;
        private String ownerEmail;

        public static PersonalRoom from(User user) {
            String personalRoomId = safeTrim(user.getPersonalRoomId());
            if (personalRoomId == null) {
                return null;
            }

            return PersonalRoom.builder()
                    .roomId(personalRoomId)
                    .roomType("PERSONAL")
                    .tenantId(user.getTenantId() == null ? null : String.valueOf(user.getTenantId()))
                    .ownerUserId(user.getUserKey())
                    .ownerEmail(user.getEmail())
                    .build();
        }
    }
}
