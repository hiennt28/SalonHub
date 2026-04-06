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
    public void consumeNotification(NotificationDto dto) {
        Notification notification = new Notification();
        notification.setBookingId(dto.getBookingId());
        notification.setUserId(dto.getUserId());
        notification.setSalonId(dto.getSalonId());
        notification.setDescription(dto.getDescription());
        notification.setType(dto.getType());
        notification.setCreatedAt(LocalDateTime.now());
        notification.setWasRead(false);

        notificationService.createNotification(notification);
    }
}
