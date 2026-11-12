package kr.co.plani.sysncinsight.api.tools.samplechatbot;

import kr.co.plani.sysncinsight.api.tools.samplechatbot.client.SampleChatbotCoreClient;
import kr.co.plani.sysncinsight.api.tools.samplechatbot.dto.ChatMessageResponse;
import kr.co.plani.sysncinsight.api.tools.samplechatbot.service.SampleChatbotService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;

class SampleChatbotServiceTest {

    @Test
    void fallsBackWhenCoreReturnsNull() {
        SampleChatbotCoreClient client = Mockito.mock(SampleChatbotCoreClient.class);
        Mockito.when(client.chat(Mockito.anyString(), Mockito.eq("hello"))).thenReturn(null);
        SampleChatbotService service = new SampleChatbotService(client);

        ChatMessageResponse result = service.sendMessage(null, "hello");

        assertThat(result.getReply()).contains("hello");
        assertThat(result.getSessionId()).startsWith("sess-");
    }
}
