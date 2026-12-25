package com.zlecaf.escrow.config;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import com.zlecaf.escrow.domain.EscrowEvent;
import com.zlecaf.escrow.domain.EscrowState;
import com.zlecaf.escrow.service.StateChangedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import static org.assertj.core.api.Assertions.assertThat;

/** Le format des messages est un contrat avec les consommateurs de la file (n8n). */
class RabbitMessageFormatTest {

    @Test
    void leMessageGardeSonFormatHistorique() {
        StateChangedEvent event = new StateChangedEvent(1L, EscrowState.INITIATED, EscrowState.FUNDS_LOCKED,
                EscrowEvent.PAY_FUNDS, 7L, new BigDecimal("1234.50"), "EUR",
                Instant.ofEpochSecond(1_798_238_303L, 227_696_971));

        Message message = new RabbitConfig().jsonMessageConverter().toMessage(event, new MessageProperties());

        assertThat(new String(message.getBody(), StandardCharsets.UTF_8)).isEqualTo(
                "{\"transactionId\":1,\"previousState\":\"INITIATED\",\"newState\":\"FUNDS_LOCKED\","
                        + "\"event\":\"PAY_FUNDS\",\"actorUserId\":7,\"amount\":1234.50,\"currency\":\"EUR\","
                        + "\"occurredAt\":1798238303.227696971}");
        assertThat(message.getMessageProperties().getContentType()).isEqualTo("application/json");
        assertThat((Object) message.getMessageProperties().getHeader("__TypeId__"))
                .isEqualTo(StateChangedEvent.class.getName());
    }
}
