package com.wl.hellollm;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/ai/function-call")
public class FunctionCallController {

    private final ChatClient chatClient;

    public FunctionCallController(DashScopeChatModel chatModel) {
        this.chatClient = ChatClient.builder(chatModel).build();
    }

    /**
     * 调用由 FunctionCallConfiguration 注册的已有 Service 工具。
     */
    @GetMapping(value = "/bean", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> callBeanFunction(
            @RequestParam(defaultValue = "上海现在几点了？") String message) {
        return chatClient.prompt()
                .user(message)
                .toolNames("getTimeFunction")
                .stream()
                .content();
    }

    /**
     * 调用通过 @Tool 和 @ToolParam 定义的新工具。
     */
    @GetMapping(value = "/tool", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> callAnnotatedTool(
            @RequestParam(defaultValue = "伦敦现在几点了？") String message) {
        return chatClient.prompt()
                .user(message)
                .tools(new TimeTools())
                .stream()
                .content();
    }

    /**
     * 关闭 Spring AI 内部工具执行，只返回模型生成的原始工具调用信息。
     */
    @GetMapping("/manual")
    public ChatResponse manualToolExecution(
            @RequestParam(defaultValue = "东京现在几点了？") String message) {
        DashScopeChatOptions options = DashScopeChatOptions.builder()
                .internalToolExecutionEnabled(false)
                .build();

        return chatClient.prompt()
                .user(message)
                .tools(new TimeTools())
                .options(options)
                .call()
                .chatResponse();
    }
}
