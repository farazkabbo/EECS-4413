package ca.yorku.eecs4413.fritzev;

import ca.yorku.eecs4413.fritzev.controller.SessionAuth;
import ca.yorku.eecs4413.fritzev.dao.CartDAO;
import ca.yorku.eecs4413.fritzev.dao.OrderDAO;
import ca.yorku.eecs4413.fritzev.dao.PaymentAttemptCounterDAO;
import ca.yorku.eecs4413.fritzev.service.cart.CartService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CheckoutShippingValidationTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    CartDAO cartDAO;

    @Autowired
    CartService cartService;

    @Autowired
    PaymentAttemptCounterDAO paymentCounterDAO;

    @Autowired
    OrderDAO orderDAO;

    @BeforeEach
    void resetCheckoutState() {
        cartDAO.findByUserId(2L).ifPresent(cart -> cartService.clearCart(cart.getId()));
        var counter = paymentCounterDAO.findById(1L).orElseThrow();
        counter.setAttempts(0);
        paymentCounterDAO.saveAndFlush(counter);
    }

    @Test
    void invalidShippingBlocksPaymentUntilAddressIsCorrected() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SessionAuth.USER_ID, 2L);
        session.setAttribute(SessionAuth.ROLE, "CUSTOMER");

        mvc.perform(post("/api/cart/items").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehicleId\":1,\"optionIds\":[],\"quantity\":1}"))
                .andExpect(status().isOk());

        String checkoutBody = mvc.perform(post("/api/checkout/start").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String checkoutId = checkoutBody.replaceAll(".*\"checkoutId\":\"([^\"]+)\".*", "$1");
        long ordersBefore = orderDAO.count();

        mvc.perform(put("/api/checkout/{id}/shipping", checkoutId).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"street":"1 Main St","city":"Toronto","province":"ON",
                                 "country":"Canada","postalCode":"!!","phone":"416-555-0101"}
                                """))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/checkout/{id}/place-order", checkoutId).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"card":{"holderName":"Alice Nguyen","cardNumber":"4111111111111111",
                                         "expiry":"12/30","cvv":"123"}}
                                """))
                .andExpect(status().isBadRequest());

        assertEquals(0, paymentCounterDAO.findById(1L).orElseThrow().getAttempts());
        assertEquals(ordersBefore, orderDAO.count());
        mvc.perform(get("/api/cart").session(session))
                .andExpect(status().isOk());

        mvc.perform(put("/api/checkout/{id}/shipping", checkoutId).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"street":"1 Main St","city":"Toronto","province":"ON",
                                 "country":"Canada","postalCode":"M3J 1P3","phone":"416-555-0101"}
                                """))
                .andExpect(status().isNoContent());
    }

    // The phone field is optional on both checkout pages, which send "" when it is left blank.
    @Test
    void blankOptionalPhoneIsAccepted() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SessionAuth.USER_ID, 2L);
        session.setAttribute(SessionAuth.ROLE, "CUSTOMER");
        mvc.perform(post("/api/cart/items").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehicleId\":1,\"optionIds\":[],\"quantity\":1}"))
                .andExpect(status().isOk());
        String checkoutId = mvc.perform(post("/api/checkout/start").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()
                .replaceAll(".*\"checkoutId\":\"([^\"]+)\".*", "$1");

        mvc.perform(put("/api/checkout/{id}/shipping", checkoutId).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"street":"1 Main St","city":"Toronto","province":"ON",
                                 "country":"Canada","postalCode":"M3J 1P3","phone":""}
                                """))
                .andExpect(status().isNoContent());
        mvc.perform(put("/api/checkout/{id}/shipping", checkoutId).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"street":"1 Main St","city":"Toronto","province":"ON",
                                 "country":"Canada","postalCode":"M3J 1P3","phone":"abc"}
                                """))
                .andExpect(status().isBadRequest());
    }
}
