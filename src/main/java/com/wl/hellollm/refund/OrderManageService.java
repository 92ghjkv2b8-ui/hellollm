package com.wl.hellollm.refund;

import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class OrderManageService {

    private final ConcurrentMap<String, String> refundNumbers = new ConcurrentHashMap<>();

    /**
     * 示例项目没有数据库，因此返回一条模拟订单信息。
     */
    public String getOrderById(String orderId) {
        return "订单号：" + orderId + "，商品名称：示例商品，订单状态：已完成";
    }

    /**
     * 使用订单号保证幂等：同一订单重复申请时返回同一个退款单号。
     */
    public String refund(String orderId, String reason) {
        String refundNo = refundNumbers.computeIfAbsent(
                orderId,
                ignored -> UUID.randomUUID().toString());

        return "退款申请成功，退款单号：" + refundNo
                + "，订单号：" + orderId
                + "，退款原因：" + reason;
    }
}
