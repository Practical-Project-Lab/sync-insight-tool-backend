package kr.co.plani.sysncinsight.api.tools.samplechatbot.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageResponse {
    private String sessionId;
    private String reply;
    private String processedAt;
}
