package kr.co.plani.sysncinsight.api.tools.samplechatbot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ChatMessageRequest {

    private String sessionId;

    @NotBlank
    @Size(max = 4000)
    private String message;
}
