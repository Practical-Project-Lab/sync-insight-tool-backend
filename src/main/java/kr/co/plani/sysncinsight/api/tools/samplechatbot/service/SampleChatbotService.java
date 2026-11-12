package kr.co.plani.sysncinsight.api.tools.samplechatbot.service;

import kr.co.plani.sysncinsight.api.tools.samplechatbot.client.SampleChatbotCoreClient;
import kr.co.plani.sysncinsight.api.tools.samplechatbot.dto.ChatMessageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SampleChatbotService {

    private final SampleChatbotCoreClient coreClient;

    public ChatMessageResponse sendMessage(String sessionId, String message) {
        String sid = (sessionId == null || sessionId.isBlank())
                ? "sess-" + UUID.randomUUID()
                : sessionId;

        ChatMessageResponse coreResult = coreClient.chat(sid, message);
        if (coreResult != null && coreResult.getReply() != null) {
            return ChatMessageResponse.builder()
                    .sessionId(coreResult.getSessionId() != null ? coreResult.getSessionId() : sid)
                    .reply(coreResult.getReply())
                    .processedAt(coreResult.getProcessedAt() != null
                            ? coreResult.getProcessedAt()
                            : LocalDateTime.now().toString())
                    .build();
        }

        return ChatMessageResponse.builder()
                .sessionId(sid)
                .reply("[Backend] Core(:8010)에 연결되지 않았습니다. "
                        + "chatbot/core를 먼저 실행했는지 확인해 주세요. (요청: " + message + ")")
                .processedAt(LocalDateTime.now().toString())
                .build();
    }
}
