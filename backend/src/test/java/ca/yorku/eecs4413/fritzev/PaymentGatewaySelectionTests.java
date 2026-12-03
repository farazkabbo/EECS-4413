package ca.yorku.eecs4413.fritzev;

import ca.yorku.eecs4413.fritzev.dao.PaymentAttemptCounterDAO;
import ca.yorku.eecs4413.fritzev.integration.payment.MockPaymentGateway;
import ca.yorku.eecs4413.fritzev.integration.payment.PaymentGateway;
import ca.yorku.eecs4413.fritzev.integration.payment.UnavailablePaymentGateway;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

// The payment adapter is chosen by fritzev.payment.provider, so the cloud deployment can use the course's mock gateway.
class PaymentGatewaySelectionTests {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withBean(PaymentAttemptCounterDAO.class, () -> mock(PaymentAttemptCounterDAO.class))
            .withUserConfiguration(MockPaymentGateway.class, UnavailablePaymentGateway.class);

    @Test
    void mockGatewayIsTheDefault() {
        runner.run(context -> assertThat(context).hasSingleBean(PaymentGateway.class)
                .getBean(PaymentGateway.class).isInstanceOf(MockPaymentGateway.class));
    }

    @Test
    void mockGatewayCanBeChosenExplicitly() {
        runner.withPropertyValues("fritzev.payment.provider=mock")
                .run(context -> assertThat(context).getBean(PaymentGateway.class).isInstanceOf(MockPaymentGateway.class));
    }

    @Test
    void noneSelectsTheFailClosedGateway() {
        runner.withPropertyValues("fritzev.payment.provider=none")
                .run(context -> assertThat(context).hasSingleBean(PaymentGateway.class)
                        .getBean(PaymentGateway.class).isInstanceOf(UnavailablePaymentGateway.class));
    }
}
