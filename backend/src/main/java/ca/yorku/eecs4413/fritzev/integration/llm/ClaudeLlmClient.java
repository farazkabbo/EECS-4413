package ca.yorku.eecs4413.fritzev.integration.llm;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.models.beta.messages.BetaFallbacksParam;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaStopReason;
import com.anthropic.models.beta.messages.MessageCreateParams;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.stream.Collectors;

// M16 LLM adapter backed by the Claude API (Anthropic Java SDK). Any API failure becomes a friendly reply,
// so the chat widget never shows a stack trace and the key never leaves the server.
public class ClaudeLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(ClaudeLlmClient.class);

    static final String UNAVAILABLE = "Sorry, the assistant is unavailable right now. Please try again in a moment or browse the catalogue.";
    static final String REFUSED = "Sorry, I can't help with that. I can answer questions about Fritz EV vehicles, prices, test drives and charging.";
    // Server-side fallback: if the model declines a request, the API retries it on a suitable fallback model.
    private static final String FALLBACK_BETA = "server-side-fallback-2026-07-01";

    private final AnthropicClient client;
    private final String model;

    public ClaudeLlmClient(String apiKey, String model) {
        this(AnthropicOkHttpClient.builder()
                .apiKey(apiKey)
                .timeout(Duration.ofSeconds(25))   // a chat reply should not hang the widget
                .maxRetries(1)
                .build(), model);
    }

    ClaudeLlmClient(AnthropicClient client, String model) {
        this.client = client;
        this.model = model;
    }

    @Override
    public String complete(String systemPrompt, String userMessage) {
        MessageCreateParams params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(16000L)
                .system(systemPrompt)
                .addUserMessage(userMessage)
                // Short catalogue answers do not need deep reasoning; low effort keeps replies fast and cheap.
                .outputConfig(BetaOutputConfig.builder().effort(BetaOutputConfig.Effort.LOW).build())
                .addBeta(FALLBACK_BETA)
                .fallbacks(BetaFallbacksParam.ofDefault())
                .build();
        try {
            BetaMessage response = client.beta().messages().create(params);
            if (response.stopReason().filter(BetaStopReason.REFUSAL::equals).isPresent()) {
                return REFUSED;
            }
            String text = response.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(textBlock -> textBlock.text())
                    .collect(Collectors.joining("\n"))
                    .trim();
            return text.isEmpty() ? UNAVAILABLE : text;
        } catch (RateLimitException e) {
            log.warn("Claude API rate limit reached");
            return UNAVAILABLE;
        } catch (AnthropicServiceException e) {
            log.warn("Claude API error: HTTP {}", e.statusCode());
            return UNAVAILABLE;
        } catch (AnthropicIoException e) {
            log.warn("Claude API unreachable: {}", e.getMessage());
            return UNAVAILABLE;
        }
    }
}
