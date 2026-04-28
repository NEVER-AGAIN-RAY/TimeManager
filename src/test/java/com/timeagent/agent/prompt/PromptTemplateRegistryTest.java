package com.timeagent.agent.prompt;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

class PromptTemplateRegistryTest {

    @Test
    void shouldLoadPromptTemplateByVersion() {
        PromptTemplateRegistry registry = new PromptTemplateRegistry(new DefaultResourceLoader());

        String content = registry.load("decision/interrupt-priority", "v1");

        assertTrue(content.contains("IMMEDIATE"));
    }
}
