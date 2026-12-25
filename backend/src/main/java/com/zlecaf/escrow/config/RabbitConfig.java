package com.zlecaf.escrow.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * RabbitMQ topology. State-change events are published to a topic exchange with
 * routing key {@code escrow.state.<STATE>}, decoupling the escrow core from the
 * n8n orchestrator that consumes them.
 */
@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "escrow.events";
    public static final String QUEUE = "escrow.events.queue";
    public static final String ROUTING_PREFIX = "escrow.state.";

    @Bean
    public TopicExchange escrowExchange() {
        return ExchangeBuilder.topicExchange(EXCHANGE).durable(true).build();
    }

    @Bean
    public Queue escrowQueue() {
        return QueueBuilder.durable(QUEUE).build();
    }

    @Bean
    public Binding escrowBinding(Queue escrowQueue, TopicExchange escrowExchange) {
        return BindingBuilder.bind(escrowQueue).to(escrowExchange).with(ROUTING_PREFIX + "#");
    }

    /**
     * Jackson 3 écrit les dates en ISO-8601 par défaut. Les messages de cette file ont
     * toujours porté {@code occurredAt} en secondes epoch : ce format est conservé pour
     * ne pas casser les consommateurs (n8n).
     */
    @Bean
    public JacksonJsonMessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter(JsonMapper.builder()
                .enable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
                .build());
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         JacksonJsonMessageConverter converter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(converter);
        return template;
    }
}
