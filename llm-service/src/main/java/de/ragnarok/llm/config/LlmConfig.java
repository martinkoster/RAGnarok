package de.ragnarok.llm.config;

import de.ragnarok.llm.client.OllamaLlmClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(LlmProperties.class)
public class LlmConfig {

    @Bean
    public OllamaLlmClient ollamaLlmClient(final LlmProperties props) {
        return new OllamaLlmClient(props.getOllamaUrl(), props.getModel());
    }
}
