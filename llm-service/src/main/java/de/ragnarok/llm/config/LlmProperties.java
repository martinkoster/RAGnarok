package de.ragnarok.llm.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "llm")
public class LlmProperties {

    private String ollamaUrl = "http://localhost:11434";
    private String model = "llama3.2";
}
