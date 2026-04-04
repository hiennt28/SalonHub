package com.example.message;

import com.example.domain.BookingStatus;
import com.example.event.BookingCancelEvent;
import com.example.payload.dto.PaymentOrder;
import com.example.service.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.messaging.simp.SimpMessagingTemplate;
@Component
@RequiredArgsConstructor
public class BookingEventConsumer {
    private final BookingService bookingService;
    private final SimpMessagingTemplate messagingTemplate;
    @RabbitListener(queues = "booking-queue")
    public void bookingUpdateListener(PaymentOrder paymentOrder) {
        bookingService.markBookingConfirmed(paymentOrder);
    }
    @RabbitListener(queues = "booking-cancel-queue")
    public void handleBookingCancel(BookingCancelEvent event) {
        bookingService.updateBookingStatus(event.getBookingId(), BookingStatus.CANCELLED);

        // Push WebSocket báo user
        messagingTemplate.convertAndSend(
            "/topic/booking-cancelled/" + event.getBookingId(),
            "CANCELLED"
        );
    }
}
