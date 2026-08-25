package com.wl.hellollm.refund;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record OrderChat(
        @JsonPropertyDescription("订单号") String orderId,
        @JsonPropertyDescription("用户 ID") String userId,
        @JsonPropertyDescription("本次售后对话的唯一 ID") String chatId,
        @JsonPropertyDescription("对话状态") ChatStatus status) {
}
