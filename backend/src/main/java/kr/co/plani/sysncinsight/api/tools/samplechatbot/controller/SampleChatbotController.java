package kr.co.plani.sysncinsight.api.tools.samplechatbot.controller;

import jakarta.validation.Valid;
import kr.co.plani.sysncinsight.api.tools.samplechatbot.dto.ChatMessageRequest;
import kr.co.plani.sysncinsight.api.tools.samplechatbot.dto.ChatMessageResponse;
import kr.co.plani.sysncinsight.api.tools.samplechatbot.dto.CommonResponse;
import kr.co.plani.sysncinsight.api.tools.samplechatbot.service.SampleChatbotService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tools/sample-chatbot")
@RequiredArgsConstructor
public class SampleChatbotController {

    private final SampleChatbotService sampleChatbotService;

    @PostMapping("/messages")
    public CommonResponse<ChatMessageResponse> sendMessage(@Valid @RequestBody ChatMessageRequest request) {
        return CommonResponse.success(
                sampleChatbotService.sendMessage(request.getSessionId(), request.getMessage()));
    }
}
