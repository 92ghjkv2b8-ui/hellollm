package com.wl.hellollm;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import org.springframework.stereotype.Service;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class TimeService {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z");

    public Response getTimeByZoneId(Request request) {
        try {
            ZoneId zoneId = ZoneId.of(request.zoneId());
            return new Response(ZonedDateTime.now(zoneId).format(FORMATTER));
        } catch (DateTimeException exception) {
            return new Response("无效时区：" + request.zoneId()
                    + "，请使用 Asia/Shanghai 这类标准 ZoneId");
        }
    }

    public record Request(
            @JsonProperty(required = true, value = "zoneId")
            @JsonPropertyDescription("标准时区 ID，例如 Asia/Shanghai、Europe/London")
            String zoneId) {
    }

    public record Response(String time) {
    }
}
