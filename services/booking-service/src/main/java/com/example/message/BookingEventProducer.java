package com.example.message;

import com.example.domain.PaymentMethod;
import com.example.event.PaymentCreateEvent;
import com.example.payload.dto.BookingDto;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BookingEventProducer {
    private final RabbitTemplate rabbitTemplate;

    public void sendPaymentCreateEvent(BookingDto bookingDto, PaymentMethod paymentMethod) {
        PaymentCreateEvent event = new PaymentCreateEvent();
        event.setBookingDto(bookingDto);
        event.setPaymentMethod(paymentMethod);

        rabbitTemplate.convertAndSend("payment-queue", event);
    }
}
