package com.wl.hellollm;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/ai")
public class DashScopeChatModelNew {

    private final DashScopeChatModel dashScopeChatModel;

    private final ChatClient chatClient;

    /**
     * 构造方法
     */
    public DashScopeChatModelNew(DashScopeChatModel dashScopeChatModel) {

        this.dashScopeChatModel = dashScopeChatModel;

        this.chatClient = ChatClient.builder(dashScopeChatModel)
                .defaultAdvisors(
                        new SimpleLoggerAdvisor()
                )
                .defaultSystem("请使用英文回答用户的问题")
                .defaultOptions(
                        DashScopeChatOptions.builder()
                                .model("qwen-plus")
                                .temperature(0.7)
                                .build()
                )
                .build();
    }


    // =========================================================
    // 1. ChatModel 非流式调用
    // =========================================================

    @GetMapping("/model/call")
    public String modelCall(@RequestParam String message) {

        return dashScopeChatModel.call(message);
    }


    // =========================================================
    // 2. ChatModel 流式调用
    // =========================================================

    @GetMapping(
            value = "/model/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    public Flux<String> modelStream(
            @RequestParam String message,
            HttpServletResponse response) {

        response.setContentType("text/event-stream");
        response.setCharacterEncoding("UTF-8");

        Prompt prompt = new Prompt(message);

        return dashScopeChatModel
                .stream(prompt)
                .map(chatResponse ->
                        chatResponse
                                .getResult()
                                .getOutput()
                                .getText()
                );
    }


    // =========================================================
    // 3. Prompt
    // =========================================================

    @GetMapping("/model/prompt")
    public String prompt(@RequestParam String message) {

        UserMessage userMessage =
                new UserMessage(message);

        Prompt prompt =
                new Prompt(userMessage);

        ChatResponse response =
                dashScopeChatModel.call(prompt);

        return response
                .getResult()
                .getOutput()
                .getText();
    }


    // =========================================================
    // 4. Message
    // =========================================================

    @GetMapping("/model/message")
    public String message(@RequestParam String question) {

        SystemMessage systemMessage =
                new SystemMessage(
                        "你是一个Java技术专家，请使用简单易懂的方式回答问题"
                );

        UserMessage userMessage =
                new UserMessage(question);

        List<Message> messages =
                List.of(
                        systemMessage,
                        userMessage
                );

        Prompt prompt =
                new Prompt(messages);

        ChatResponse response =
                dashScopeChatModel.call(prompt);

        return response
                .getResult()
                .getOutput()
                .getText();
    }


    // =========================================================
    // 5. ChatOptions
    // =========================================================

    @GetMapping("/model/options")
    public String options(@RequestParam String message) {

        DashScopeChatOptions options =
                DashScopeChatOptions.builder()
                        .model("qwen-plus")
                        .temperature(0.8)
                        .topP(0.8)
                        .build();

        Prompt prompt =
                new Prompt(
                        message,
                        options
                );

        ChatResponse response =
                dashScopeChatModel.call(prompt);

        return response
                .getResult()
                .getOutput()
                .getText();
    }


    // =========================================================
    // 6. ChatResponse
    // =========================================================

    @GetMapping("/model/response")
    public ChatResponse chatResponse(@RequestParam String message) {

        Prompt prompt =
                new Prompt(message);

        return dashScopeChatModel.call(prompt);
    }


    // =========================================================
    // 7. ChatClient 普通调用
    // =========================================================

    @GetMapping("/client/call")
    public String clientCall(@RequestParam String message) {

        return chatClient
                .prompt()
                .user(message)
                .call()
                .content();
    }


    // =========================================================
    // 8. ChatClient 流式调用
    // =========================================================

    @GetMapping(
            value = "/client/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    public Flux<String> clientStream(
            @RequestParam String message,
            HttpServletResponse response) {

        response.setContentType("text/event-stream");
        response.setCharacterEncoding("UTF-8");

        return chatClient
                .prompt()
                .user(message)
                .stream()
                .content();
    }


    // =========================================================
    // 9. defaultSystem
    // =========================================================

    @GetMapping("/client/default-system")
    public String defaultSystem(@RequestParam String message) {

        return chatClient
                .prompt()
                .user(message)
                .call()
                .content();
    }


    // =========================================================
    // 10. 当前请求重新指定 System
    // =========================================================

    @GetMapping("/client/system")
    public String overrideSystem(@RequestParam String message) {

        return chatClient
                .prompt()
                .system("请使用韩语回答用户的问题")
                .user(message)
                .call()
                .content();
    }


    // =========================================================
    // 11. 当前请求动态指定 Options
    // =========================================================

    @GetMapping("/client/options")
    public String clientOptions(@RequestParam String message) {

        return chatClient
                .prompt()
                .options(
                        DashScopeChatOptions.builder()
                                .model("qwen-plus")
                                .temperature(0.2)
                                .build()
                )
                .user(message)
                .call()
                .content();
    }


    // =========================================================
    // 12. Tool Calling
    // =========================================================

    @GetMapping("/client/tool")
    public String tool(
            @RequestParam(defaultValue = "现在几点了？")
            String message) {

        return chatClient
                .prompt()
                .user(message)
                .tools(new DateTimeTools())
                .call()
                .content();
    }


    /**
     * 提供给大模型调用的工具
     */
    public static class DateTimeTools {

        @Tool(description = "获取服务器当前日期和时间")
        public String getCurrentDateTime() {

            return LocalDateTime
                    .now()
                    .toString();
        }
    }
}