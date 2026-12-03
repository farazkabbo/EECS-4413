package ca.yorku.eecs4413.fritzev.integration.llm; 

// Offline LLM adapter, used when no ANTHROPIC_API_KEY is configured (local runs and tests). 
public class StubLlmClient implements LlmClient { 

    static final String REPLY = "The Fritz EV assistant is not connected yet. Please browse the catalogue or visit the support page."; 

    @Override 
    public String complete(String systemPrompt, String userMessage) { 
        return REPLY; 
    } 
} 
