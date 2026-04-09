package com.example.message;

import com.example.model.Notification;
import com.example.payload.dto.NotificationDto;
import com.example.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationEventConsumer {
    private final NotificationService notificationService;

    @RabbitListener(queues = "notification-queue")
    public void createNotificationEventListener(NotificationDto notificationDto) {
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
