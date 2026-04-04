package com.example.message;

import com.example.domain.BookingStatus;
import com.example.event.BookingCancelEvent;
import com.example.event.PaymentLinkEvent;
import com.example.service.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

// Consumer lắng nghe Payment Service gửi link về
@Component
@RequiredArgsConstructor
public class PaymentLinkConsumer {
    private final SimpMessagingTemplate messagingTemplate;
    private final BookingService bookingService;

    @RabbitListener(queues = "payment-link-queue")
    public void handlePaymentLinkCreated(PaymentLinkEvent event) {
        // Lưu vào DB
        bookingService.savePaymentLink(event.getBookingId(), event.getPaymentLink());

        // Push qua WebSocket
        messagingTemplate.convertAndSend(
            "/topic/payment-link/" + event.getBookingId(),
            event.getPaymentLink()
        );
    }

    @RabbitListener(queues = "booking-cancel-queue")
    public void handleBookingCancel(BookingCancelEvent event) {
        // Cập nhật DB
        bookingService.updateBookingStatus(event.getBookingId(), BookingStatus.CANCELLED);

        // Push qua WebSocket báo user
        messagingTemplate.convertAndSend(
            "/topic/booking-cancelled/" + event.getBookingId(),
            "CANCELLED"
        );
    }
}

