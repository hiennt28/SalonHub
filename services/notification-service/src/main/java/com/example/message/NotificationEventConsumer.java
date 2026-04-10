package com.example.message;

import com.example.model.Notification;
import com.example.payload.dto.NotificationDto;
import com.example.repository.NotificationRepository;
import com.example.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEventConsumer {
    private final NotificationService notificationService;
    private final NotificationRepository notificationRepository;

    @RabbitListener(queues = "notification-queue")
    public void createNotificationEventListener(NotificationDto notificationDto) {
        // 1. Chặn lặp ngay tại cửa ngõ Consumer
        boolean exists = notificationRepository.existsByBookingIdAndType(
                notificationDto.getBookingId(), 
                notificationDto.getType()
        );

        if (exists) {
            log.info("Bỏ qua thông báo lặp: Booking {} - Type {}", 
                     notificationDto.getBookingId(), notificationDto.getType());
            return;
        }

        // 2. Chuyển đổi DTO sang Model và lưu
        Notification notification = new Notification();
        notification.setType(notificationDto.getType());
        notification.setDescription(notificationDto.getDescription());
        notification.setWasRead(notificationDto.getWasRead());
        notification.setUserId(notificationDto.getUserId());
        notification.setBookingId(notificationDto.getBookingId());
        notification.setSalonId(notificationDto.getSalonId());
        notification.setCreatedAt(notificationDto.getCreatedAt());
        
        notificationService.createNotification(notification);
    }
}