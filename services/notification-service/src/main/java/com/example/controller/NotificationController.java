package com.example.controller;

import com.example.mapper.NotificationMapper;
import com.example.model.Notification;
import com.example.payload.dto.BookingDto;
import com.example.payload.dto.NotificationDto;
import com.example.payload.dto.SalonDto;
import com.example.payload.dto.UserDto;
import com.example.service.NotificationService;
import com.example.service.client.BookingFeignClient;
import com.example.service.client.SalonFeignClient;
import com.example.service.client.UserFeignClient;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;


@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;
    private final BookingFeignClient bookingFeignClient;
    private final UserFeignClient userFeignClient;
    private final SalonFeignClient salonFeignClient;

    @PostMapping
    public ResponseEntity<NotificationDto> createNotification(
            @RequestBody Notification notification) {
        NotificationDto createdNotification = notificationService
                .createNotification(notification);


        return ResponseEntity.ok(createdNotification);
    }
    

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<NotificationDto>> getNotificationsByUserId(
            @PathVariable Long userId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String jwtToken) {
        UserDto currentUser = userFeignClient.getUserProfile(jwtToken).getBody();
        if (currentUser == null || !userId.equals(currentUser.getId())) {
            throw new RuntimeException("You are not allowed to view these notifications.");
        }

        List<Notification> notifications = notificationService
                .getAllNotificationsByUserId(userId);

        List<NotificationDto> notificationDTOS=notifications.stream().map((notification)-> {
            BookingDto bookingDTO= bookingFeignClient
                    .getBookingById(notification.getBookingId()).getBody();
            SalonDto salonDto = bookingDTO != null && bookingDTO.getSalonId() != null
                    ? salonFeignClient.getSalonById(bookingDTO.getSalonId()).getBody()
                    : null;
            return NotificationMapper.mapToNotificationDto(notification, bookingDTO, salonDto);
        }).collect(Collectors.toList());

        return ResponseEntity.ok(notificationDTOS);
    }


    /* 
    @GetMapping
    public ResponseEntity<List<Notification>> getNotifications() {
        List<Notification> notifications = notificationService
                .getAllNotifications();
        return ResponseEntity.ok(notifications);
    }*/

    
    @PutMapping("/{notificationId}/read")
    public ResponseEntity<NotificationDto> markNotificationAsRead(
            @PathVariable Long notificationId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String jwtToken) {
        Notification existingNotification = notificationService.getNotificationById(notificationId);
        authorizeNotificationAccess(existingNotification, jwtToken);

        Notification updatedNotification = notificationService
                .markNotificationAsRead(notificationId);
        BookingDto bookingDTO= bookingFeignClient
                .getBookingById(updatedNotification.getBookingId()).getBody();

        NotificationDto notificationDTO= NotificationMapper.mapToNotificationDto(
                updatedNotification,
                bookingDTO,
                bookingDTO != null && bookingDTO.getSalonId() != null
                        ? salonFeignClient.getSalonById(bookingDTO.getSalonId()).getBody()
                        : null
        );

        return ResponseEntity.ok(notificationDTO);
    }

    /* 
    @DeleteMapping("/{notificationId}")
    public ResponseEntity<Void> deleteNotification(
            @PathVariable Long notificationId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String jwtToken) {
        Notification existingNotification = notificationService.getNotificationById(notificationId);
        authorizeNotificationAccess(existingNotification, jwtToken);

        notificationService.deleteNotification(notificationId);
        return ResponseEntity.noContent().build();
    }*/

    
    private void authorizeNotificationAccess(Notification notification, String jwtToken) {
        UserDto currentUser = userFeignClient.getUserProfile(jwtToken).getBody();
        if (currentUser != null && notification.getUserId() != null
                && notification.getUserId().equals(currentUser.getId())) {
            return;
        }

        try {
            SalonDto ownerSalon = salonFeignClient.getSalonByOwnerAccessToken(jwtToken).getBody();
            if (ownerSalon != null && notification.getSalonId() != null
                    && notification.getSalonId().equals(ownerSalon.getId())) {
                return;
            }
        } catch (Exception ignored) {
            // Ignore owner lookup failures here and fall through to the permission error below.
        }

        throw new RuntimeException("You are not allowed to access this notification.");
    }
    
}
