package com.example.message;

import com.example.event.BookingCancelEvent;
import com.example.event.PaymentCreateEvent;
import com.example.event.PaymentLinkEvent;
import com.example.payload.dto.UserDto;
import com.example.payload.response.PaymentLinkResponse;
import com.example.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;



@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventConsumer {
    private final PaymentService paymentService;
    private final RabbitTemplate rabbitTemplate;

    @RabbitListener(queues = "payment-queue")
    public void handlePaymentCreate(PaymentCreateEvent event) {
        log.info("Nhận event bookingId={}, amount={}, customerId={}",
            event.getBookingDto() != null ? event.getBookingDto().getId() : "NULL",
            event.getBookingDto() != null ? event.getBookingDto().getTotalPrice() : "NULL",
            event.getBookingDto() != null ? event.getBookingDto().getCustomerId() : "NULL"
        );

        try {
            UserDto userDto = new UserDto();
            userDto.setId(event.getBookingDto().getCustomerId());

            PaymentLinkResponse response = paymentService.createOrder(
                userDto,
                event.getBookingDto(),
                event.getPaymentMethod()
            );

            PaymentLinkEvent linkEvent = new PaymentLinkEvent(
                event.getBookingDto().getId(),
                response.getPaymentLinkUrl()
            );
            rabbitTemplate.convertAndSend("payment-link-queue", linkEvent);

        } catch (Exception e) {
            log.error("Payment failed for bookingId: {}",
                event.getBookingDto() != null ? event.getBookingDto().getId() : "NULL", e);

            BookingCancelEvent cancelEvent = new BookingCancelEvent(
                event.getBookingDto().getId()
            );
            rabbitTemplate.convertAndSend("booking-cancel-queue", cancelEvent);
        }
    }
}
