package ca.yorku.eecs4413.fritzev;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class RecommendationChatTests {

    @Autowired
    MockMvc mvc;

    @Test
    void recommendationsRankAvailableVehiclesAndRespectLimit() throws Exception {
        mvc.perform(post("/api/recommendations?max=3").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dailyCommuteKm":40,"homeCharging":true,"seatsNeeded":5,
                                 "maxBudget":100000,"preferredShape":"SUV"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].vehicle.status", everyItem(is("AVAILABLE"))))
                .andExpect(jsonPath("$[*].score", everyItem(allOf(greaterThanOrEqualTo(0), lessThanOrEqualTo(100)))))
                .andExpect(jsonPath("$[0].reason", not(isEmptyOrNullString())))
                // tests run without an API key, so the offline stub is used and the rules rank the vehicles
                .andExpect(jsonPath("$[*].source", everyItem(is("rules"))));
    }

    @Test
    void recommendationNotesAreLimitedTo300Characters() throws Exception {
        mvc.perform(post("/api/recommendations").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dailyCommuteKm\":40,\"homeCharging\":true,\"notes\":\"" + "x".repeat(301) + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void recommendationsRejectOutOfRangeLimit() throws Exception {
        mvc.perform(post("/api/recommendations?max=21").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dailyCommuteKm":40,"homeCharging":true,"seatsNeeded":5,
                                 "maxBudget":100000,"preferredShape":"SUV"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void chatApiReturnsTheConfiguredProviderResponse() throws Exception {
        mvc.perform(post("/api/chat").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Which SUVs are available?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply", containsString("not connected yet")));
    }
}
