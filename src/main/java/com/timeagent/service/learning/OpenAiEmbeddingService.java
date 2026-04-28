package com.timeagent.service.learning;

import com.timeagent.agent.governance.AiCallContext;
import com.timeagent.agent.governance.AiCapability;
import com.timeagent.agent.governance.AiGateway;
import com.timeagent.agent.OpenAiRestClientFactory;
import com.timeagent.common.security.HashingService;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.timeagent.common.exception.BizException;
import com.timeagent.common.exception.ErrorCode;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class OpenAiEmbeddingService implements EmbeddingService {

    private static final String PROVIDER = "openai-compatible";
    private final RestClient restClient;
    private final AiGateway aiGateway;
    private final String embeddingModel;
    private final int embeddingDimensions;
    private final HashingService hashingService;

    public OpenAiEmbeddingService(
            AiGateway aiGateway,
            OpenAiRestClientFactory restClientFactory,
            HashingService hashingService,
            @Value("${spring.ai.openai.base-url}") String baseUrl,
            @Value("${spring.ai.openai.api-key:}") String apiKey,
            @Value("${time-agent.learning.embedding-model:text-embedding-3-small}") String embeddingModel,
            @Value("${time-agent.learning.embedding-dimensions:-1}") int embeddingDimensions) {
        this.aiGateway = aiGateway;
        this.restClient = restClientFactory.create(baseUrl, apiKey);
        this.embeddingModel = embeddingModel;
        this.embeddingDimensions = embeddingDimensions;
        this.hashingService = hashingService;
    }

    @Override
    public List<Double> embed(String text) {
        AiCallContext context = new AiCallContext(
                UUID.randomUUID().toString(),
                AiCapability.EMBEDDING,
                PROVIDER,
                embeddingModel,
                null,
                null,
                hashingService.sha256Hex(text));
        return aiGateway.execute(context, () -> callEmbedding(text), () -> {
            throw new BizException(ErrorCode.AI_CALL_DEGRADED, "Embedding调用已降级");
        });
    }

    private List<Double> callEmbedding(String text) {
        Object body = embeddingDimensions > 0
                ? new EmbeddingRequest(embeddingModel, text, embeddingDimensions)
                : new EmbeddingRequest(embeddingModel, text);
        EmbeddingResponse response = restClient.post()
                .uri("/embeddings")
                .body(body)
                .retrieve()
                .body(EmbeddingResponse.class);
        if (response == null || response.data() == null || response.data().isEmpty()) {
            throw new IllegalStateException("Embedding API 返回空结果");
        }
        return response.data().get(0).embedding();
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record EmbeddingRequest(String model, String input, Integer dimensions) {
        EmbeddingRequest(String model, String input) {
            this(model, input, null);
        }
    }

    private record EmbeddingResponse(List<EmbeddingData> data) {
    }

    private record EmbeddingData(List<Double> embedding) {
    }
}
