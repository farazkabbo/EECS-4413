package ca.yorku.eecs4413.fritzev.integration.llm; 

// M16 LLM Adapter (D1 interface ILLM). 
public interface LlmClient { 

    // Sends the instructions (system prompt) and the customer's message to the LLM and returns its text answer. 
    String complete(String systemPrompt, String userMessage); 
} 
