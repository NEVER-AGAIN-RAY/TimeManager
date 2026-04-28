package com.timeagent.agent.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.timeagent.agent.governance.AiCallContext;
import com.timeagent.agent.governance.AiCapability;
import com.timeagent.agent.governance.AiGateway;
import com.timeagent.agent.prompt.PromptTemplateRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClient;

@ExtendWith(MockitoExtension.class)
class DeepSeekDecisionAgentTest {

    @Mock
    private AiGateway aiGateway;

    @Mock
    private PromptTemplateRegistry promptTemplateRegistry;

    @Mock
    private RestClient restClient;

    @Test
    void shouldUseDecisionCapabilityInGatewayContext() {
        DeepSeekDecisionAgent agent = new DeepSeekDecisionAgent(aiGateway, promptTemplateRegistry, restClient, "deepseek-chat");
        when(promptTemplateRegistry.load("decision/interrupt-priority", "v1")).thenReturn("template");
        when(aiGateway.execute(any(), any(), any())).thenReturn(true);

        boolean result = agent.shouldInsertImmediately("我现在要处理紧急报税");

        assertThat(result).isTrue();
        ArgumentCaptor<AiCallContext> captor = ArgumentCaptor.forClass(AiCallContext.class);
        verify(aiGateway).execute(captor.capture(), any(), any());
        AiCallContext context = captor.getValue();
        assertThat(context.capability()).isEqualTo(AiCapability.DECISION);
        assertThat(context.templateKey()).isEqualTo("decision/interrupt-priority");
        assertThat(context.templateVersion()).isEqualTo("v1");
    }

    @Test
    void shouldFallbackToRulesWhenGatewayDegrades() {
        DeepSeekDecisionAgent agent = new DeepSeekDecisionAgent(aiGateway, promptTemplateRegistry, restClient, "deepseek-chat");
        when(promptTemplateRegistry.load("decision/interrupt-priority", "v1")).thenReturn("template");
        when(aiGateway.execute(any(), any(), any()))
                .thenAnswer(invocation -> invocation.<java.util.function.Supplier<Boolean>>getArgument(2).get());

        boolean urgent = agent.shouldInsertImmediately("我现在要马上处理报税");
        boolean nonUrgent = agent.shouldInsertImmediately("我想晚点看看短视频");

        assertThat(urgent).isTrue();
        assertThat(nonUrgent).isFalse();
    }
}
