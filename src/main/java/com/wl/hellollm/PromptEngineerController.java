package com.wl.hellollm;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/ai/prompt")
public class PromptEngineerController {

    private final ChatClient chatClient;
    private final ChatClient defaultPromptChatClient;

    public PromptEngineerController(DashScopeChatModel chatModel) {
        this.chatClient = ChatClient.builder(chatModel).build();
        this.defaultPromptChatClient = ChatClient.builder(chatModel)
                .defaultSystem("你是一名耐心、专业的 Java 技术导师，请使用中文回答")
                .defaultUser("回答时请先给出结论，再给出简短说明")
                .build();
    }

    /**
     * 系统提示词、用户提示词与角色设定。
     */
    @GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> rolePrompt(@RequestParam String message) {
        return chatClient.prompt()
                .system("你是一个毒舌博主，说话很噎人，请根据用户问题进行幽默回应，但不要侮辱或攻击用户")
                .user(message)
                .stream()
                .content();
    }

    /**
     * 构造 ChatClient 时设置的默认 system 和 user 提示词。
     */
    @GetMapping(value = "/defaults", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> defaultPrompts(@RequestParam String message) {
        return defaultPromptChatClient.prompt()
                .user(message)
                .stream()
                .content();
    }

    /**
     * Few-shot：通过少量示例约束数字映射规则。
     */
    @GetMapping(value = "/chat2", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> numberFewShot(@RequestParam String message) {
        return chatClient.prompt()
                .system("""
                        请根据用户输入的数字给出结果，不展示推理过程，只输出最终结果。

                        示例：
                        输入：1
                        输出：5

                        输入：2
                        输出：10

                        输入：3
                        输出：15

                        如果用户输入的不是数字，请回复：无法回答，请输入数字。
                        """)
                .user(message)
                .stream()
                .content();
    }

    /**
     * Few-shot：根据示例改写错别字并精简内容。
     */
    @GetMapping("/shot")
    public String rewriteFewShot(@RequestParam String message) {
        return chatClient.prompt()
                .system("""
                        请根据用户输入改写内容，遵循以下策略：
                        1. 改写其中的错别字。
                        2. 精简冗余内容，将核心问题整理成一句话。
                        3. 只输出 JSON，不要输出 Markdown 或额外解释。

                        示例：
                        输入：ni好
                        输出：{"错别字改写":"你好","内容精简":""}

                        输入：我今天心情不错，我想知道今天是什么天气才让我心情这么好的？
                        输出：{"错别字改写":"","内容精简":"今天是什么天气？"}
                        """)
                .user(message)
                .call()
                .content();
    }

    /**
     * 通过提示词约定 JSON 输出格式。
     */
    @GetMapping(value = "/chat3", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> jsonFormat(@RequestParam(defaultValue = "生成书籍清单") String message) {
        return chatClient.prompt()
                .system("""
                        你是一个富有创意的作家。
                        请生成三本虚构且现实中不存在的中文书籍，包含书名、作者和类别。
                        只输出 JSON 数组，不要输出 Markdown 代码块或额外说明。
                        每个对象必须包含：book_id、title、author、genre。
                        """)
                .user(message)
                .stream()
                .content();
    }

    /**
     * 指定模型处理步骤和最终输出字段。
     */
    @GetMapping(value = "/chat4", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> stepPrompt(@RequestParam String message) {
        return chatClient.prompt()
                .system("""
                        请依次完成以下操作：
                        1. 用一句中文概括用户提供的文本。
                        2. 将摘要翻译成英语。
                        3. 找出英语摘要中出现的人名。
                        4. 最终只输出 JSON 对象，包含 english_summary、names、num_names 三个字段。
                        """)
                .user(message)
                .stream()
                .content();
    }

    /**
     * 分步骤推理，并要求提供可供用户检查的简要计算过程。
     */
    @GetMapping(value = "/chat5", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> reasoningPrompt(
            @RequestParam(defaultValue = "一个水果摊有5箱苹果，每箱重15公斤。今天卖掉了35公斤，还剩下多少公斤苹果？")
            String message) {
        return chatClient.prompt()
                .system("你是一名数学老师。请给出必要的计算步骤，并在最后明确写出最终答案")
                .user(message)
                .stream()
                .content();
    }
}
