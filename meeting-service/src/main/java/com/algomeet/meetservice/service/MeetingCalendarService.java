package com.algomeet.meetservice.service;

import com.algomeet.meetservice.model.Meeting;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class MeetingCalendarService {

    private static final DateTimeFormatter ICS_DATE_TIME =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'", Locale.ROOT)
                    .withZone(ZoneOffset.UTC);

    private final LinkFactory linkFactory;

    public String generate(Meeting meeting) {
        String joinUrl = linkFactory.inviteUrl(meeting.getId(), meeting.getToken());
        Instant start = meeting.getMeetingStartTime();
        Instant end = meeting.getMeetingEndTime() != null
                ? meeting.getMeetingEndTime()
                : start.plusSeconds(3600);

        List<String> lines = new ArrayList<>();
        lines.add("BEGIN:VCALENDAR");
        lines.add("VERSION:2.0");
        lines.add("PRODID:-//AlgoMeet//Meeting Invite//EN");
        lines.add("CALSCALE:GREGORIAN");
        lines.add("METHOD:PUBLISH");
        lines.add("BEGIN:VEVENT");
        lines.add("UID:" + escapeText(meeting.getId()) + "@algomeet");
        lines.add("DTSTAMP:" + formatInstant(Instant.now()));
        lines.add("DTSTART:" + formatInstant(start));
        lines.add("DTEND:" + formatInstant(end));
        lines.add("SUMMARY:" + escapeText(defaultString(meeting.getMeetingName(), "AlgoMeet Meeting")));
        lines.add("DESCRIPTION:" + escapeText(buildDescription(meeting, joinUrl)));
        lines.add("LOCATION:" + escapeText(joinUrl));
        lines.add("URL:" + escapeText(joinUrl));

        if (meeting.getHostEmail() != null && !meeting.getHostEmail().isBlank()) {
            String hostName = defaultString(meeting.getHostName(), meeting.getHostEmail());
            lines.add("ORGANIZER;CN=" + escapeText(hostName) + ":mailto:" + meeting.getHostEmail());
        }

        if (meeting.getInvitedParticipants() != null) {
            meeting.getInvitedParticipants().stream()
                    .filter(email -> email != null && !email.isBlank())
                    .sorted(Comparator.naturalOrder())
                    .forEach(email -> lines.add("ATTENDEE;ROLE=REQ-PARTICIPANT:mailto:" + email));
        }

        if (meeting.isReminderEnabled()
                && meeting.getReminderMinutes() != null
                && meeting.getReminderMinutes() > 0) {
            lines.add("BEGIN:VALARM");
            lines.add("ACTION:DISPLAY");
            lines.add("DESCRIPTION:" + escapeText(defaultString(meeting.getMeetingName(), "AlgoMeet Meeting")));
            lines.add("TRIGGER:-PT" + meeting.getReminderMinutes() + "M");
            lines.add("END:VALARM");
        }

        lines.add("END:VEVENT");
        lines.add("END:VCALENDAR");

        return foldLines(lines);
    }

    private String buildDescription(Meeting meeting, String joinUrl) {
        StringBuilder sb = new StringBuilder();
        if (meeting.getMeetingDescription() != null && !meeting.getMeetingDescription().isBlank()) {
            sb.append(meeting.getMeetingDescription().trim());
        } else {
            sb.append("AlgoMeet meeting invitation");
        }
        sb.append("\\n\\nJoin URL: ").append(joinUrl);
        if (Boolean.TRUE.equals(meeting.isPasswordEnabled())) {
            sb.append("\\nPasscode required to join");
        }
        return sb.toString();
    }

    private String formatInstant(Instant instant) {
        return ICS_DATE_TIME.format(instant);
    }

    private String defaultString(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String escapeText(String value) {
        return value
                .replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\r\n", "\\n")
                .replace("\n", "\\n");
    }

    private String foldLines(List<String> lines) {
        StringBuilder out = new StringBuilder();
        for (String line : lines) {
            appendFoldedLine(out, line);
        }
        return out.toString();
    }

    private void appendFoldedLine(StringBuilder out, String line) {
        final int maxLen = 75;
        int index = 0;
        while (index < line.length()) {
            int end = Math.min(index + maxLen, line.length());
            if (index == 0) {
                out.append(line, index, end).append("\r\n");
            } else {
                out.append(' ').append(line, index, end).append("\r\n");
            }
            index = end;
        }
        if (line.isEmpty()) {
            out.append("\r\n");
        }
    }
}
