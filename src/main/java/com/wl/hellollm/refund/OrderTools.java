package com.wl.hellollm.refund;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class OrderTools {

    private final OrderManageService orderManageService;

    public OrderTools(OrderManageService orderManageService) {
        this.orderManageService = orderManageService;
    }

    @Tool(
            name = "apply_refund",
            description = "仅当用户明确确认商品存在严重质量问题后，根据订单号发起退款；不喜欢、普通尺寸不合适或物流慢时禁止调用")
    public String refund(
            @ToolParam(description = "需要退款的订单编号，必须来自当前会话的订单信息")
            String orderId,
            @ToolParam(description = "明确、简短的商品质量问题退款原因")
            String reason) {
        if (orderId == null || orderId.isBlank()) {
            return "退款失败：订单号不能为空，请使用当前会话中已有的订单号";
        }
        if (reason == null || reason.isBlank()) {
            return "退款失败：必须提供明确的商品质量问题原因";
        }

        return orderManageService.refund(orderId, reason);
    }
}
