package kr.co.plani.sysncinsight.api.tools.samplechatbot.client;

import jakarta.annotation.PostConstruct;
import kr.co.plani.sysncinsight.api.tools.samplechatbot.dto.ChatMessageResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.Map;

@Component
public class SampleChatbotCoreClient {

    private static final Logger log = LoggerFactory.getLogger(SampleChatbotCoreClient.class);

    private final WebClient webClient;
    private final String coreBaseUrl;
    private final String corePath;

    public SampleChatbotCoreClient(
            WebClient.Builder builder,
            @Value("${tool.sample-chatbot.core-base-url:http://localhost:8010}") String coreBaseUrl,
            @Value("${tool.sample-chatbot.core-path:/tools/sample-chatbot/messages}") String corePath) {
        this.coreBaseUrl = coreBaseUrl;
        this.corePath = corePath;
        this.webClient = builder.baseUrl(coreBaseUrl).build();
    }

    @PostConstruct
    void logCoreTarget() {
        log.info("Sample Chatbot → Core 연동: {}{}", coreBaseUrl, corePath);
    }

    public ChatMessageResponse chat(String sessionId, String message) {
        try {
            return webClient.post()
                    .uri(corePath)
                    .bodyValue(Map.of(
                            "sessionId", sessionId != null ? sessionId : "",
                            "message", message))
                    .retrieve()
                    .bodyToMono(ChatMessageResponse.class)
                    .block();
        } catch (WebClientResponseException e) {
            log.warn("Core 호출 실패 (HTTP {}): {}{}", e.getStatusCode().value(), coreBaseUrl, corePath);
            return null;
        } catch (Exception e) {
            log.warn("Core 호출 실패: {}{} — {}", coreBaseUrl, corePath, e.getMessage());
            return null;
        }
    }
}
