package com.timeagent.agent.impl;

import com.timeagent.agent.DecisionAgent;
import com.timeagent.agent.OpenAiRestClientFactory;
import com.timeagent.agent.governance.AiCallContext;
import com.timeagent.agent.governance.AiCapability;
import com.timeagent.agent.governance.AiGateway;
import com.timeagent.agent.prompt.PromptTemplateRegistry;
import com.timeagent.common.security.HashingService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Slf4j
@Component
public class DeepSeekDecisionAgent implements DecisionAgent {

    private static final String DEFAULT_PROVIDER = "openai-compatible";
    private static final String TEMPLATE_KEY = "decision/interrupt-priority";
    private static final String TEMPLATE_VERSION = "v1";
    private final AiGateway aiGateway;
    private final PromptTemplateRegistry promptTemplateRegistry;
    private final RestClient restClient;
    private final String model;

    public DeepSeekDecisionAgent(
            AiGateway aiGateway,
            PromptTemplateRegistry promptTemplateRegistry,
            OpenAiRestClientFactory restClientFactory,
            HashingService hashingService,
            @Value("${time-agent.ai.provider-name:openai-compatible}") String provider,
            @Value("${spring.ai.openai.base-url}") String baseUrl,
            @Value("${spring.ai.openai.api-key:}") String apiKey,
            @Value("${spring.ai.openai.chat.options.model:deepseek-chat}") String model) {
        this(
                aiGateway,
                promptTemplateRegistry,
                restClientFactory.create(baseUrl, apiKey),
                hashingService,
                provider,
                model);
    }

    DeepSeekDecisionAgent(
            AiGateway aiGateway,
            PromptTemplateRegistry promptTemplateRegistry,
            RestClient restClient,
            HashingService hashingService,
            String provider,
            String model) {
        this.aiGateway = aiGateway;
        this.promptTemplateRegistry = promptTemplateRegistry;
        this.restClient = restClient;
        this.hashingService = hashingService;
        this.provider = provider == null || provider.isBlank() ? DEFAULT_PROVIDER : provider;
        this.model = model;
    }

    DeepSeekDecisionAgent(
            AiGateway aiGateway,
            PromptTemplateRegistry promptTemplateRegistry,
            RestClient restClient,
            String model) {
        this(aiGateway, promptTemplateRegistry, restClient, new HashingService(), DEFAULT_PROVIDER, model);
    }
    private final HashingService hashingService;
    private final String provider;

    @Override
    public boolean shouldInsertImmediately(String interruptRequest) {
        try {
            String promptTemplate = promptTemplateRegistry.load(TEMPLATE_KEY, TEMPLATE_VERSION);
            AiCallContext context = new AiCallContext(
                    UUID.randomUUID().toString(),
                    AiCapability.DECISION,
                    provider,
                    model,
                    TEMPLATE_KEY,
                    TEMPLATE_VERSION,
                    hashingService.sha256Hex(interruptRequest));
            return aiGateway.execute(
                    context,
                    () -> callDecisionModel(promptTemplate, interruptRequest),
                    () -> fallbackByRules(interruptRequest));
        } catch (RuntimeException ex) {
            log.warn("AI decision failed, fallback to buffer mode. reason={}", ex.getMessage());
            return false;
        }
    }

    private boolean callDecisionModel(String template, String interruptRequest) {
        ChatCompletionResponse response = restClient.post()
                .uri("/chat/completions")
                .body(Map.of(
                        "model", model,
                        "messages", List.of(
                                Map.of("role", "system", "content", template),
                                Map.of("role", "user", "content", "打断请求: " + (interruptRequest == null ? "" : interruptRequest)))))
                .retrieve()
                .body(ChatCompletionResponse.class);
        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new IllegalStateException("Decision API 返回空结果");
        }
        String content = response.choices().get(0).message().content();
        if (content == null) {
            throw new IllegalStateException("Decision API 返回空内容");
        }
        return "IMMEDIATE".equalsIgnoreCase(content.trim());
    }

    private boolean fallbackByRules(String interruptRequest) {
        String lower = interruptRequest == null ? "" : interruptRequest.toLowerCase();
        return lower.contains("紧急")
                || lower.contains("马上")
                || lower.contains("立即")
                || lower.contains("urgent")
                || lower.contains("asap");
    }

    private record ChatCompletionResponse(List<ChatChoice> choices) {
    }

    private record ChatChoice(ChatMessage message) {
    }

    private record ChatMessage(String content) {
    }
}
