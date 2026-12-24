package it.russello.contocorrente.delivery.kafka;

import it.russello.contocorrente.domain.port.in.UpdateAccountBalancePort;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import org.springframework.util.backoff.FixedBackOff;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.kafka.consumer-enabled", havingValue = "true")
public class TransactionBalanceUpdateListener {
    private final UpdateAccountBalancePort updateAccountBalancePort;

    @KafkaListener(topics = "${app.kafka.transaction-topic}")
    public void updateBalance(
            @Header(KafkaHeaders.RECEIVED_KEY) String accountId,
            String amount) {

        updateAccountBalancePort.updateBalance(
                Long.parseLong(accountId),
                new BigDecimal(amount));
    }

    @Bean
    public DefaultErrorHandler transactionKafkaErrorHandler() {
        return new DefaultErrorHandler(
                new FixedBackOff(
                        1000L,
                        FixedBackOff.UNLIMITED_ATTEMPTS));
    }
}