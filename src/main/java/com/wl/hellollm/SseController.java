package com.wl.hellollm;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/stream/output")
public class SseController {

    @GetMapping(value = "/sse/emitter", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter emitterStream() {
        SseEmitter emitter = new SseEmitter(60_000L);
        ExecutorService executor = Executors.newSingleThreadExecutor();

        executor.submit(() -> {
            try {
                for (int i = 0; i < 10; i++) {
                    emitter.send(SseEmitter.event().data("Message " + i));
                    Thread.sleep(1_000);
                }
                emitter.complete();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                emitter.completeWithError(ex);
            } catch (IOException ex) {
                emitter.completeWithError(ex);
            } finally {
                executor.shutdown();
            }
        });

        return emitter;
    }

    @GetMapping(value = "/sse/streaming", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<StreamingResponseBody> streamingResponseBody() {
        StreamingResponseBody body = outputStream -> {
            for (int i = 0; i < 10; i++) {
                String event = "data: data chunk " + i + "\n\n";
                outputStream.write(event.getBytes(StandardCharsets.UTF_8));
                outputStream.flush();

                try {
                    Thread.sleep(500);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Streaming response interrupted", ex);
                }
            }
        };

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.TEXT_EVENT_STREAM_VALUE)
                .body(body);
    }

    @GetMapping(value = "/sse/flux", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> fluxStream() {
        return Flux.interval(Duration.ofSeconds(1))
                .take(10)
                .map(sequence -> "Stream element - " + sequence);
    }
}
