package com.timeagent.service.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.timeagent.agent.OpenAiRestClientFactory;
import com.timeagent.agent.governance.AiGateway;
import com.timeagent.common.exception.BizException;
import com.timeagent.common.security.HashingService;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OpenAiEmbeddingServiceTest {

    @Mock
    private AiGateway aiGateway;

    @Test
    void shouldCallGatewayAndReturnEmbeddingResult() {
        OpenAiEmbeddingService service = new OpenAiEmbeddingService(
                aiGateway,
                new OpenAiRestClientFactory(),
                new HashingService(),
                "https://api.deepseek.com",
                "token",
                "text-embedding-3-small",
                -1);
        when(aiGateway.execute(any(), any(), any())).thenReturn(List.of(0.1, 0.2));

        List<Double> vector = service.embed("写周报");

        assertEquals(List.of(0.1, 0.2), vector);
        verify(aiGateway).execute(any(), any(), any());
    }

    @Test
    void shouldThrowBizExceptionWhenGatewayUsesFallback() {
        OpenAiEmbeddingService service = new OpenAiEmbeddingService(
                aiGateway,
                new OpenAiRestClientFactory(),
                new HashingService(),
                "https://api.deepseek.com",
                "token",
                "text-embedding-3-small",
                -1);
        when(aiGateway.execute(any(), any(), any())).thenAnswer(invocation -> {
            Supplier<List<Double>> fallback = invocation.getArgument(2);
            return fallback.get();
        });

        assertThrows(BizException.class, () -> service.embed("写周报"));
        verify(aiGateway).execute(any(), any(), any());
    }
}
