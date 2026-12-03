package ca.yorku.eecs4413.fritzev.integration.payment;

import ca.yorku.eecs4413.fritzev.controller.dto.CardInfo;
import ca.yorku.eecs4413.fritzev.exception.PaymentUnavailableException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Fails closed: used when fritzev.payment.provider=none, i.e. no mock and no real provider is wanted. */
@Component
@ConditionalOnProperty(name = "fritzev.payment.provider", havingValue = "none")
public class UnavailablePaymentGateway implements PaymentGateway {
    @Override
    public PaymentResult authorize(CardInfo card, BigDecimal amount) {
        throw new PaymentUnavailableException("Payment processing is not configured");
    }
}
