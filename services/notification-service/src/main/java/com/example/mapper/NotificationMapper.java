package com.example.mapper;

import com.example.model.Notification;
import com.example.payload.dto.BookingDto;
import com.example.payload.dto.NotificationDto;
import com.example.payload.dto.SalonDto;
import com.example.service.client.BookingFeignClient;

import java.util.List;

public class NotificationMapper {
    public static NotificationDto mapToNotificationDto(
            Notification notification,
            BookingDto bookingDto,
            SalonDto salonDto) {

        NotificationDto notificationDto = new NotificationDto();
        notificationDto.setId(notification.getId());
        notificationDto.setType(notification.getType());
        notificationDto.setDescription(notification.getDescription());
        notificationDto.setSalonId(notification.getSalonId());
        notificationDto.setBookingId(notification.getBookingId());
        notificationDto.setWasRead(notification.getWasRead());
        notificationDto.setUserId(notification.getUserId());
        notificationDto.setCreatedAt(notification.getCreatedAt());
        notificationDto.setBooking(bookingDto);
        notificationDto.setSalonName(salonDto != null ? salonDto.getName() : null);
        return notificationDto;
    }

    public static List<NotificationDto> mapToNotificationDtoList(List<Notification> notifications, BookingFeignClient bookingFeignClient) {
        return notifications.stream()
                .map(notification -> NotificationMapper.mapToNotificationDto(notification, bookingFeignClient.getBookingById(notification.getBookingId()).getBody(), null))
                .toList();
    }
}
