package ca.yorku.eecs4413.fritzev.integration.payment;

import ca.yorku.eecs4413.fritzev.controller.dto.CardInfo;
import ca.yorku.eecs4413.fritzev.exception.PaymentUnavailableException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Production fails closed until a real, tokenized payment provider is configured. */
@Component
@Profile("!dev & !test")
public class UnavailablePaymentGateway implements PaymentGateway {
    @Override
    public PaymentResult authorize(CardInfo card, BigDecimal amount) {
        throw new PaymentUnavailableException("Payment processing is not configured");
    }
}
