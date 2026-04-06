package com.example.message;

import com.example.payload.dto.NotificationDto;
import com.example.payload.dto.UserDto;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class NotificationEventProducer {
    private final RabbitTemplate rabbitTemplate;

    public void sendBookingCreatedNotification(Long bookingId, Long salonId, UserDto customer) {
        NotificationDto notificationDto = new NotificationDto();
        notificationDto.setBookingId(bookingId);
        notificationDto.setSalonId(salonId);
        notificationDto.setType("BOOKING_CREATED");
        notificationDto.setDescription(buildBookingCreatedMessage(customer, bookingId));
        notificationDto.setCreatedAt(LocalDateTime.now());

        rabbitTemplate.convertAndSend("notification-queue", notificationDto);
    }

    public void sendBookingCancelledNotification(Long bookingId, Long userId, String reason) {
        NotificationDto notificationDto = new NotificationDto();
        notificationDto.setBookingId(bookingId);
        notificationDto.setUserId(userId);
        notificationDto.setType("BOOKING_CANCELLED");
        notificationDto.setDescription(buildBookingCancelledMessage(bookingId, reason));
        notificationDto.setCreatedAt(LocalDateTime.now());

        rabbitTemplate.convertAndSend("notification-queue", notificationDto);
    }

    private String buildBookingCreatedMessage(UserDto customer, Long bookingId) {
        String customerName = null;
        if (customer != null) {
            if (customer.getFullName() != null && !customer.getFullName().isBlank()) {
                customerName = customer.getFullName();
            } else if (customer.getEmail() != null && !customer.getEmail().isBlank()) {
                customerName = customer.getEmail();
            }
        }

        if (customerName == null || customerName.isBlank()) {
            customerName = "Khách hàng";
        }

        return customerName + " đã đặt lịch #" + bookingId + " và đang chờ thanh toán.";
    }

    private String buildBookingCancelledMessage(Long bookingId, String reason) {
        StringBuilder message = new StringBuilder("Salon đã hủy lịch hẹn #")
                .append(bookingId)
                .append(".");

        if (reason != null && !reason.isBlank()) {
            message.append(" Lý do: ").append(reason.trim());
        }

        return message.toString();
    }
}
