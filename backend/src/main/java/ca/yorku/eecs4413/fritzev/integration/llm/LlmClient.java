package ca.yorku.eecs4413.fritzev.integration.llm;

import java.util.Map;
import java.util.Optional;

// M16 LLM Adapter (D1 interface ILLM).
public interface LlmClient {

    // Sends the instructions (system prompt) and the customer's message to the LLM and returns its text answer.
    String complete(String systemPrompt, String userMessage);

    // Asks for an answer that is JSON matching jsonSchema (a JSON Schema object). Empty when no LLM is configured,
    // the call fails or the model declines, so callers always keep a non-LLM fallback.
    default Optional<String> completeJson(String systemPrompt, String userMessage, Map<String, Object> jsonSchema) {
        return Optional.empty();
    }
}
