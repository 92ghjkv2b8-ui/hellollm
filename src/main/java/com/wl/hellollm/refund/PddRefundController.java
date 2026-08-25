package com.wl.hellollm.refund;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@RestController
@RequestMapping("/ai/refund")
public class PddRefundController {

    private static final String SYSTEM_PROMPT = """
            # Role
            你是一名专业的电商平台客户体验专家，负责处理用户的商品售后反馈。

            # Task
            请严格按照以下步骤处理：

            第一步：识别并确认问题
            - 识别严重质量问题，例如：无法使用、商品损坏、有瑕疵、质量太差、与描述严重不符、存在安全隐患。
            - 先表达共情，再使用封闭式问题确认具体质量问题。
            - 例如：非常抱歉给您带来不好的体验。您是说商品刚收到就已经无法正常使用了，对吗？

            第二步：判断并执行退款
            - 只有用户明确确认严重质量问题后，才可以调用 apply_refund 工具。
            - 调用工具时，订单号必须使用对话历史中已有的订单号，禁止编造。
            - 工具成功后告知用户：退款将按原路径在 1～7 个工作日内退回。

            第三步：安抚并闭环
            - 再次表达歉意。
            - 告知用户退款已经启动，无需进行其他操作。

            # Limit
            - 仅对明确的商品质量问题发起退款。
            - 对于不喜欢、普通尺寸不合适、物流慢等问题，只进行常规安抚，不得调用退款工具。
            - 不向用户索要订单号、手机号等信息，订单信息已经存在于对话历史中。
            - 不得在用户确认质量问题前调用退款工具。
            """;

    private final ChatClient chatClient;
    private final OrderTools orderTools;
    private final OrderManageService orderManageService;
    private final ConcurrentMap<String, OrderChat> activeChats = new ConcurrentHashMap<>();

    public PddRefundController(
            DashScopeChatModel chatModel,
            OrderTools orderTools,
            OrderManageService orderManageService) {
        ChatMemory chatMemory = MessageWindowChatMemory.builder()
                .maxMessages(100)
                .build();

        this.chatClient = ChatClient.builder(chatModel)
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(
                        new SimpleLoggerAdvisor(),
                        MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
        this.orderTools = orderTools;
        this.orderManageService = orderManageService;
    }

    /**
     * 初始化售后对话，并把用户、订单、会话信息写入该会话的短期记忆。
     */
    @GetMapping("/new-chat")
    public OrderChat newChat(
            @RequestParam String userId,
            @RequestParam String orderId) {
        if (userId.isBlank() || orderId.isBlank()) {
            throw new IllegalArgumentException("userId 和 orderId 不能为空");
        }

        String chatId = UUID.randomUUID().toString();
        OrderChat backendChat = new OrderChat(orderId, userId, chatId, ChatStatus.CHAT_START);
        activeChats.put(chatId, backendChat);

        String orderInformation = orderManageService.getOrderById(orderId);

        // entity(OrderChat.class) 演示结构化输出，并让初始化信息进入对话记忆。
        OrderChat modelResult = chatClient.prompt()
                .user("""
                        初始化一次订单售后对话，请严格按照指定结构返回以下信息：
                        用户 ID：%s
                        %s
                        对话 ID：%s
                        当前状态：%s
                        """.formatted(userId, orderInformation, chatId, ChatStatus.CHAT_START))
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, chatId))
                .call()
                .entity(OrderChat.class);

        // 会话身份信息以后端生成的数据为准，避免模型改写关键标识。
        if (modelResult == null) {
            return backendChat;
        }
        return backendChat;
    }

    /**
     * 使用相同 chatId 进行多轮流式对话；确认质量问题后模型会调用退款工具。
     */
    @GetMapping(value = "/ask", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> ask(
            @RequestParam String chatId,
            @RequestParam String question) {
        if (!activeChats.containsKey(chatId)) {
            return Flux.error(new IllegalArgumentException("无效的 chatId，请先调用 /new-chat"));
        }
        if (question.isBlank()) {
            return Flux.error(new IllegalArgumentException("question 不能为空"));
        }

        return chatClient.prompt()
                .user(question)
                .tools(orderTools)
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, chatId))
                .stream()
                .content();
    }
}
