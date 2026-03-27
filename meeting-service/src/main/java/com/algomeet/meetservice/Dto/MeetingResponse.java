package com.algomeet.meetservice.Dto;

import com.algomeet.meetservice.model.Meeting;
import lombok.AllArgsConstructor;
import lombok.Builder;import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MeetingResponse<T> {
    private Boolean success;
    private String code;
    private String message;
    private T data;
    private int status;
    private Instant timestamp;

    public static <T> MeetingResponse<T> success(String code, String message, T data) {
        return  MeetingResponse.<T>builder()
                .success(true)
                .code(code)
                .message(message)
                .data(data)
                .status(200)
                .timestamp(Instant.now())
                .build();

    }

    public static <T> MeetingResponse<T> error(String code, String message, int status) {
        return MeetingResponse.<T>builder()
                .success(false)
                .code(code)
                .message(message)
                .data(null)
                .status(status)
                .timestamp(Instant.now())
                .build();
    }
}
