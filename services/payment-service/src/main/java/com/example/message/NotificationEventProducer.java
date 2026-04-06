package com.example.message;

import com.example.payload.dto.NotificationDto;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class NotificationEventProducer {
    private final RabbitTemplate rabbitTemplate;

    public void sendCustomerPaymentSuccessNotification(Long bookingId, Long userId) {
        NotificationDto notificationDto = new NotificationDto();
        notificationDto.setBookingId(bookingId);
        notificationDto.setUserId(userId);
        notificationDto.setDescription("Bạn đã thanh toán thành công cho lịch hẹn #" + bookingId + ".");
        notificationDto.setType("PAYMENT_SUCCESS_CUSTOMER");
        notificationDto.setCreatedAt(LocalDateTime.now());

        rabbitTemplate.convertAndSend("notification-queue", notificationDto);
        System.out.println("Đã gửi tin");
    }

    public void sendSalonPaymentSuccessNotification(Long bookingId,
                                                    Long salonId,
                                                    String customerName) {
        NotificationDto notificationDto = new NotificationDto();
        notificationDto.setBookingId(bookingId);
        notificationDto.setSalonId(salonId);
        notificationDto.setDescription(buildSalonPaymentMessage(bookingId, customerName));
        notificationDto.setType("PAYMENT_SUCCESS_SALON");
        notificationDto.setCreatedAt(LocalDateTime.now());

        rabbitTemplate.convertAndSend("notification-queue", notificationDto);
    }

    private String buildSalonPaymentMessage(Long bookingId, String customerName) {
        String resolvedName = (customerName == null || customerName.isBlank())
                ? "Khách hàng"
                : customerName;
        return resolvedName + " đã thanh toán thành công cho lịch hẹn #" + bookingId + ".";
    }
}
