package com.example.controller;

import com.example.mapper.NotificationMapper;
import com.example.model.Notification;
import com.example.payload.dto.BookingDto;
import com.example.payload.dto.NotificationDto;
import com.example.payload.dto.SalonDto;
import com.example.service.NotificationService;
import com.example.service.client.BookingFeignClient;
import com.example.service.client.SalonFeignClient;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/notifications/salon-owner")
@RequiredArgsConstructor
public class SalonNotificationController {
    private final NotificationService notificationService;
    private final BookingFeignClient bookingFeignClient;
    private final SalonFeignClient salonFeignClient;

    @GetMapping("/salon/{salonId}")
    public ResponseEntity<List<NotificationDto>> getNotificationsBySalonId(
            @PathVariable Long salonId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String jwtToken) {
        SalonDto ownerSalon;
        try {
            ownerSalon = salonFeignClient.getSalonByOwnerAccessToken(jwtToken).getBody();
        } catch (Exception e) {
            throw new RuntimeException("You are not allowed to view these notifications.");
        }

        if (ownerSalon == null || !salonId.equals(ownerSalon.getId())) {
            throw new RuntimeException("You are not allowed to view these notifications.");
        }

        List<Notification> notifications = notificationService
                .getAllNotificationsBySalonId(salonId);
        List<NotificationDto> notificationDTOS=notifications
                .stream()
                .map((notification)-> {
                    BookingDto bookingDTO= bookingFeignClient
                            .getBookingById(notification.getBookingId()).getBody();
                    SalonDto salonDto = bookingDTO != null && bookingDTO.getSalonId() != null
                            ? salonFeignClient.getSalonById(bookingDTO.getSalonId()).getBody()
                            : null;
                    return NotificationMapper.mapToNotificationDto(notification, bookingDTO, salonDto);
                }).collect(Collectors.toList());
        return ResponseEntity.ok(notificationDTOS);
    }
}
