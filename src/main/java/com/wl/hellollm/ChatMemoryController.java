package com.wl.hellollm;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/ai/memory")
public class ChatMemoryController {

    private final DashScopeChatModel chatModel;
    private final ChatMemory chatMemory;
    private final ChatClient memoryChatClient;

    public ChatMemoryController(DashScopeChatModel chatModel) {
        this.chatModel = chatModel;
        this.chatMemory = MessageWindowChatMemory.builder()
                .maxMessages(10)
                .build();

        this.memoryChatClient = ChatClient.builder(chatModel)
                .defaultSystem("你是一名耐心、专业的对话助手")
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultOptions(DashScopeChatOptions.builder()
                        .topP(0.7)
                        .build())
                .build();
    }

    /**
     * 方式一：手动构造完整的历史消息列表，再一次性发送给模型。
     */
    @GetMapping("/call1")
    public String manualMessageList() {
        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage("你是一名旅行推荐师"));
        messages.add(new UserMessage("我想去新疆玩"));
        messages.add(new AssistantMessage("好的，我知道了，你要去新疆。请问你准备什么时候去？"));
        messages.add(new UserMessage("我准备元旦的时候去玩"));
        messages.add(new AssistantMessage("好的，请问你想体验哪些内容？"));
        messages.add(new UserMessage("我喜欢自然风光，请结合前面的信息给我一些建议"));

        return responseText(chatModel.call(new Prompt(messages)));
    }

    /**
     * 方式一的多轮版本：每轮都把模型回答加入 List<Message>，供下一轮使用。
     */
    @GetMapping("/manual-rounds")
    public String manualConversation() {
        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage("你是一名游戏设计师"));

        String firstAnswer = askWithHistory(messages, "我想设计一个回合制游戏");
        messages.add(new AssistantMessage(firstAnswer));

        String secondAnswer = askWithHistory(messages, "能帮我结合一些二次元元素吗？");
        messages.add(new AssistantMessage(secondAnswer));

        return askWithHistory(messages, "如果主要面向女性玩家，还需要做哪些改进？");
    }

    /**
     * 方式二：Advisor 根据 conversationId 自动读取并保存历史消息。
     * 多次请求传入相同 conversationId 即属于同一个会话。
     */
    @GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chat(
            @RequestParam String message,
            @RequestParam String conversationId) {
        return memoryChatClient
                .prompt()
                .user(message)
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream()
                .content();
    }

    /**
     * 查看指定会话当前保存的消息，便于理解窗口记忆的内容。
     */
    @GetMapping("/messages")
    public List<Message> messages(@RequestParam String conversationId) {
        return chatMemory.get(conversationId);
    }

    /**
     * 清空指定会话，清空后再次提问时模型不再拥有此前的短期记忆。
     *
     */
    @DeleteMapping("/clear")
    public String clear(@RequestParam String conversationId) {
        chatMemory.clear(conversationId);
        return "已清空会话：" + conversationId;
    }

    private String askWithHistory(List<Message> messages, String question) {
        messages.add(new UserMessage(question));



        return responseText(chatModel.call(new Prompt(messages)));
    }

    private String responseText(ChatResponse response) {
        return response.getResult().getOutput().getText();
    }
}
