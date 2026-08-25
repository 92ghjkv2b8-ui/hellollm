package com.wl.hellollm;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

public class TimeTools {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z");

    /**
     * 使用 @Tool 从零定义一个新工具。
     */
    @Tool(description = "根据标准时区 ID 获取该时区的当前日期和时间")
    public String getTimeByZoneId(
            @ToolParam(description = "标准时区 ID，例如 Asia/Shanghai、Europe/London")
            String zoneId) {
        try {
            return ZonedDateTime.now(ZoneId.of(zoneId)).format(FORMATTER);
        } catch (DateTimeException exception) {
            return "无效时区：" + zoneId + "，请使用 Asia/Shanghai 这类标准 ZoneId";
        }
    }
}
