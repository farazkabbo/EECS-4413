package ca.yorku.eecs4413.fritzev.integration.llm;

import ca.yorku.eecs4413.fritzev.dao.VehicleDAO;
import ca.yorku.eecs4413.fritzev.domain.Shape;
import ca.yorku.eecs4413.fritzev.domain.Vehicle;
import ca.yorku.eecs4413.fritzev.domain.VehicleCondition;
import ca.yorku.eecs4413.fritzev.domain.VehicleStatus;
import ca.yorku.eecs4413.fritzev.exception.BadRequestException;
import ca.yorku.eecs4413.fritzev.service.chatbot.ChatbotServiceImpl;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// M16 LLM adapter and M13 chatbot: adapter selection, failure handling and the prompt sent to the model.
class LlmAdapterTests {

    @Test
    void usesTheStubWithoutAnApiKeyAndClaudeWithOne() {
        LlmConfig config = new LlmConfig();
        assertInstanceOf(StubLlmClient.class, config.llmClient("", "claude-opus-5-5"));
        assertInstanceOf(StubLlmClient.class, config.llmClient("   ", "claude-opus-5-5"));
        assertInstanceOf(ClaudeLlmClient.class, config.llmClient("sk-ant-test", "claude-opus-5-5"));
    }

    @Test
    void anUnreachableApiGivesAFriendlyReplyInsteadOfAnError() {
        var unreachable = AnthropicOkHttpClient.builder()
                .apiKey("sk-ant-test")
                .baseUrl("http://127.0.0.1:9")   // nothing listens here
                .timeout(Duration.ofSeconds(3))
                .maxRetries(0)
                .build();
        String reply = new ClaudeLlmClient(unreachable, "claude-opus-5-5").complete("system", "Which SUVs do you have?");
        assertEquals(ClaudeLlmClient.UNAVAILABLE, reply);
    }

    @Test
    void chatbotSendsTheCatalogueAsInstructionsAndTheQuestionSeparately() {
        Vehicle ioniq = new Vehicle();
        ioniq.setId(3L); ioniq.setBrand("Hyundai"); ioniq.setModel("IONIQ 5"); ioniq.setModelYear(2025);
        ioniq.setShape(Shape.SUV); ioniq.setVehicleCondition(VehicleCondition.NEW); ioniq.setRangeKm(488);
        ioniq.setSeats(5); ioniq.setPrice(new BigDecimal("58999.00")); ioniq.setStatus(VehicleStatus.AVAILABLE);
        Vehicle sold = new Vehicle();
        sold.setId(14L); sold.setBrand("Tesla"); sold.setModel("Model S"); sold.setModelYear(2022);
        sold.setShape(Shape.SEDAN); sold.setVehicleCondition(VehicleCondition.USED); sold.setRangeKm(560);
        sold.setPrice(new BigDecimal("79900.00")); sold.setStatus(VehicleStatus.SOLD);
        VehicleDAO vehicleDAO = mock(VehicleDAO.class);
        when(vehicleDAO.findAll()).thenReturn(List.of(ioniq, sold));

        AtomicReference<String> system = new AtomicReference<>();
        AtomicReference<String> question = new AtomicReference<>();
        LlmClient recording = (systemPrompt, userMessage) -> {
            system.set(systemPrompt);
            question.set(userMessage);
            return "The Hyundai IONIQ 5 is a good fit: /vehicles/3";
        };
        var chatbot = new ChatbotServiceImpl(vehicleDAO, recording);

        assertEquals("The Hyundai IONIQ 5 is a good fit: /vehicles/3",
                chatbot.sendMessage("s-1", "  Which SUVs do you have?  ").reply());
        assertEquals("Which SUVs do you have?", question.get());
        assertTrue(system.get().contains("#3 Hyundai IONIQ 5 2025 (NEW SUV), 488 km range, 5 seats, $58999.00, page /vehicles/3"));
        assertFalse(system.get().contains("Model S"), "sold vehicles are not offered");
        assertThrows(BadRequestException.class, () -> chatbot.sendMessage("s-1", "   "));
    }
}
