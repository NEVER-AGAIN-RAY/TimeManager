package com.timeagent.agent.prompt;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PromptTemplateRegistry {

    private final ResourceLoader resourceLoader;
    private final Map<String, String> cache = new ConcurrentHashMap<>();

    public String load(String templateKey, String version) {
        String resolvedVersion = (version == null || version.isBlank()) ? "v1" : version.trim();
        String cacheKey = templateKey + ":" + resolvedVersion;
        return cache.computeIfAbsent(cacheKey, key -> readTemplate(templateKey, resolvedVersion));
    }

    private String readTemplate(String templateKey, String version) {
        String location = "classpath:prompts/" + templateKey + "/" + version + ".md";
        Resource resource = resourceLoader.getResource(location);
        if (!resource.exists()) {
            throw new IllegalArgumentException("Prompt template not found: " + location);
        }
        try {
            return new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load prompt template: " + location, ex);
        }
    }
}
