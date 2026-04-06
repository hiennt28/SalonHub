package com.example.service.impl;

import com.example.mapper.NotificationMapper;
import com.example.model.Notification;
import com.example.payload.dto.BookingDto;
import com.example.payload.dto.NotificationDto;
import com.example.payload.dto.SalonDto;
import com.example.repository.NotificationRepository;
import com.example.service.NotificationService;
import com.example.service.client.BookingFeignClient;
import com.example.service.client.SalonFeignClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {
    private final NotificationRepository notificationRepository;
    private final BookingFeignClient bookingFeignClient;
    private final SalonFeignClient salonFeignClient;
    private final RealTimeCommunicationService communicationService;

    @Override
    public NotificationDto createNotification(Notification notification) {
        if (notification.getCreatedAt() == null) {
            notification.setCreatedAt(LocalDateTime.now());
        }
        if (notification.getWasRead() == null) {
            notification.setWasRead(false);
        }

<<<<<<< Updated upstream
        BookingDto bookingDto = bookingFeignClient
            .getBookingById(savedNotification.getBookingId()).getBody();

        NotificationDto notificationDto = NotificationMapper.mapToNotificationDto(
            savedNotification, bookingDto);

        // ✅ Fix: gửi đúng object thay vì new NotificationDto()
        communicationService.sendNotification(notificationDto);

=======
        Notification savedNotification = notificationRepository.save(notification);
        BookingDto bookingDto = bookingFeignClient.getBookingById(savedNotification.getBookingId()).getBody();
        SalonDto salonDto = loadSalon(savedNotification.getSalonId(), bookingDto);

        NotificationDto notificationDto = NotificationMapper.mapToNotificationDto(
                savedNotification,
                bookingDto,
                salonDto
        );
        communicationService.sendNotification(notificationDto);
>>>>>>> Stashed changes
        return notificationDto;
    }

    @Override
    public List<Notification> getAllNotificationsByUserId(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Override
    public List<Notification> getAllNotificationsBySalonId(Long salonId) {
        return notificationRepository.findBySalonIdOrderByCreatedAtDesc(salonId);
    }

    @Override
    public Notification getNotificationById(Long notificationId) {
        return notificationRepository.findById(notificationId).orElseThrow();
    }

    @Override
    public Notification markNotificationAsRead(Long notificationId) {
<<<<<<< Updated upstream
        return notificationRepository.findById(notificationId).map(
            notification -> {
                notification.setWasRead(true);
                return notificationRepository.save(notification);
            }
        ).orElseThrow();
=======
        Notification notification = getNotificationById(notificationId);
        notification.setWasRead(true);
        return notificationRepository.save(notification);
>>>>>>> Stashed changes
    }

    @Override
    public List<Notification> getAllNotifications() {
        return notificationRepository.findAll();
    }

    @Override
    public void deleteNotification(Long notificationId) {
        notificationRepository.deleteById(notificationId);
    }

    private SalonDto loadSalon(Long salonId, BookingDto bookingDto) {
        Long resolvedSalonId = salonId != null ? salonId : bookingDto != null ? bookingDto.getSalonId() : null;
        if (resolvedSalonId == null) {
            return null;
        }

        try {
            return salonFeignClient.getSalonById(resolvedSalonId).getBody();
        } catch (Exception ignored) {
            return null;
        }
    }
}
