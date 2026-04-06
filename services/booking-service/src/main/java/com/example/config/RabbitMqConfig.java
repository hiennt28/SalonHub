package com.example.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
//import org.springframework.amqp.support.converter.Jackson2JavaTypeMapperImpl;

@Configuration
public class RabbitMqConfig {
//    @Bean
//    public Jackson2JsonMessageConverter jackson2JsonMessageConverter() {
//        return new Jackson2JsonMessageConverter();
//    }

    @Bean
    public Jackson2JsonMessageConverter jackson2JsonMessageConverter() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(mapper);
//        converter.setTypePrecedence(Jackson2JavaTypeMapperImpl.TypePrecedence.INFERRED);
        return converter;
    }
    @Bean
    public RabbitTemplate rabbitTemplate(
            ConnectionFactory connectionFactory,
            Jackson2JsonMessageConverter jackson2JsonMessageConverter
    ) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jackson2JsonMessageConverter);
        return template;
    }

    @Bean
    public Queue createBookingQueue() {
        return new Queue("booking-queue",true);
    }

    @Bean
    public Queue createPaymentQueue() {
        return new Queue("payment-queue");
    }
    // RabbitMqConfig.java - thêm queue
    @Bean
    public Queue paymentLinkQueue() {
        return new Queue("payment-link-queue");
    }
    @Bean
    public Queue bookingCancelQueue() {
        return new Queue("booking-cancel-queue");
    }

    @Bean
    public Queue createNotificationQueue() {
        return new Queue("notification-queue");
    }
}
