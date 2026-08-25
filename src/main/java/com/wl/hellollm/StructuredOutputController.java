package com.wl.hellollm;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.converter.ListOutputConverter;
import org.springframework.ai.converter.MapOutputConverter;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.convert.support.DefaultConversionService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/ai/structure")
public class StructuredOutputController {

    private static final String SYSTEM_PROMPT = "你是一名专业的图书推荐人员";

    private final ChatClient chatClient;

    public StructuredOutputController(DashScopeChatModel chatModel) {
        this.chatClient = ChatClient.builder(chatModel).build();
    }

    /**
     * 将 BeanOutputConverter 生成的格式要求手动添加到提示词中，并流式返回 JSON 文本。
     * 流式结果还未完整，不能在此处直接转换成 Book。
     */
    @GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamBookJson() {
        BeanOutputConverter<Book> converter = new BeanOutputConverter<>(Book.class);
        PromptTemplate promptTemplate = new PromptTemplate("""
                请推荐一本 Java 相关的书。
                {format}
                """);

        return chatClient
                .prompt(promptTemplate.create(Map.of("format", converter.getFormat())))
                .system(SYSTEM_PROMPT)
                .stream()
                .content();
    }

    /**
     * 先获得完整字符串，再通过 BeanOutputConverter 手动转换为 Book。
     */
    @GetMapping("/chat1")
    public Book convertBookManually() {
        BeanOutputConverter<Book> converter = new BeanOutputConverter<>(Book.class);
        PromptTemplate promptTemplate = new PromptTemplate("""
                请推荐一本 Java 相关的书。
                {format}
                """);

        String content = chatClient
                .prompt(promptTemplate.create(Map.of("format", converter.getFormat())))
                .system(SYSTEM_PROMPT)
                .call()
                .content();

        return converter.convert(content);
    }

    /**
     * 使用 ChatClient 的 entity(Class) 自动添加格式约束并转换成 Bean。
     */
    @GetMapping("/chat2")
    public Book convertBookAutomatically() {
        return chatClient
                .prompt("请推荐一本 Java 相关的书")
                .system(SYSTEM_PROMPT)
                .call()
                .entity(Book.class);
    }

    /**
     * ListOutputConverter 适合转换简单的字符串列表。
     */
    @GetMapping("/list")
    public List<String> stringList(
            @RequestParam(defaultValue = "请推荐5本Java相关的书，只需要书名") String message) {
        return chatClient
                .prompt(message)
                .system(SYSTEM_PROMPT)
                .call()
                .entity(new ListOutputConverter(new DefaultConversionService()));
    }

    /**
     * 使用 ParameterizedTypeReference 将结果转换成 List<Book>。
     */
    @GetMapping("/books")
    public List<Book> bookList(
            @RequestParam(defaultValue = "请推荐3本Java相关的书") String message) {
        return chatClient
                .prompt(message)
                .system(SYSTEM_PROMPT)
                .call()
                .entity(new ParameterizedTypeReference<List<Book>>() {
                });
    }

    /**
     * MapOutputConverter 将模型输出转换成 Map<String, Object>。
     */
    @GetMapping("/map")
    public Map<String, Object> bookMap(
            @RequestParam(defaultValue = "请推荐一本心理学相关的书，包含书名、作者、价格和出版时间")
            String message) {
        return chatClient
                .prompt(message + "。请以书名作为 key，以书籍信息对象作为 value")
                .system(SYSTEM_PROMPT)
                .call()
                .entity(new MapOutputConverter());
    }

    public record Book(
            @JsonPropertyDescription("书籍名称") String title,
            @JsonPropertyDescription("作者姓名") String author,
            @JsonPropertyDescription("书籍内容简介") String description,
            @JsonPropertyDescription("书籍价格，单位为人民币元") BigDecimal price) {
    }
}
