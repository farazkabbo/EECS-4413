package ca.yorku.eecs4413.fritzev.integration.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Picks the LLM adapter: Claude when an API key is configured, otherwise the offline stub.
@Configuration
public class LlmConfig {

    private static final Logger log = LoggerFactory.getLogger(LlmConfig.class);

    @Bean
    LlmClient llmClient(@Value("${fritzev.llm.api-key:}") String apiKey,
                        @Value("${fritzev.llm.model:claude-opus-5-5}") String model) {
        if (apiKey == null || apiKey.isBlank()) {
            log.info("ANTHROPIC_API_KEY is not set: the chatbot uses the offline stub");
            return new StubLlmClient();
        }
        log.info("Chatbot uses Claude model {}", model);
        return new ClaudeLlmClient(apiKey.trim(), model);
    }
}
