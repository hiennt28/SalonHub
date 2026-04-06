package com.example.message;

import com.example.model.Notification;
import com.example.payload.dto.NotificationDto;
import com.example.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class NotificationEventConsumer {
    private final NotificationService notificationService;

    @RabbitListener(queues = "notification-queue")
<<<<<<< Updated upstream
    public void consumeNotification(NotificationDto dto) {
        Notification notification = new Notification();
        notification.setBookingId(dto.getBookingId());
        notification.setUserId(dto.getUserId());
        notification.setSalonId(dto.getSalonId());
        notification.setDescription(dto.getDescription());
        notification.setType(dto.getType());
        notification.setCreatedAt(LocalDateTime.now());
        notification.setWasRead(false);

=======
    public void createNotificationEventListener(NotificationDto notificationDto) {
        Notification notification = new Notification();
        notification.setType(notificationDto.getType());
        notification.setDescription(notificationDto.getDescription());
        notification.setWasRead(notificationDto.getWasRead());
        notification.setUserId(notificationDto.getUserId());
        notification.setBookingId(notificationDto.getBookingId());
        notification.setSalonId(notificationDto.getSalonId());
        notification.setCreatedAt(notificationDto.getCreatedAt());
>>>>>>> Stashed changes
        notificationService.createNotification(notification);
    }
}
