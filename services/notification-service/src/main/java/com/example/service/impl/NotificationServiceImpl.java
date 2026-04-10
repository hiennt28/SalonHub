package com.example.service.impl;

import com.example.mapper.NotificationMapper;
import com.example.model.Notification;
import com.example.payload.dto.BookingDto;
import com.example.payload.dto.NotificationDto;
import com.example.payload.dto.SalonDto;
import com.example.repository.NotificationRepository;
import com.example.service.NotificationService;
import com.example.service.RealTimeCommunicationService;
import com.example.service.client.BookingFeignClient;
import com.example.service.client.SalonFeignClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {
    private final NotificationRepository notificationRepository;
    private final BookingFeignClient bookingFeignClient;
    private final SalonFeignClient salonFeignClient;
    private final RealTimeCommunicationService communicationService;

    @Override
    @Transactional // Đảm bảo tính nguyên tử
    public NotificationDto createNotification(Notification notification) {
        // 1. Kiểm tra lại lần nữa trong Transaction (Double-check)
        if (notificationRepository.existsByBookingIdAndType(notification.getBookingId(), notification.getType())) {
            log.warn("Notification for Booking {} with type {} already exists.", 
                     notification.getBookingId(), notification.getType());
            return null;
        }

        if (notification.getCreatedAt() == null) {
            notification.setCreatedAt(LocalDateTime.now());
        }
        if (notification.getWasRead() == null) {
            notification.setWasRead(false);
        }

        try {
            // 2. Lưu vào DB (Postgres sẽ chặn nếu vi phạm Unique Constraint)
            Notification savedNotification = notificationRepository.save(notification);

            // 3. Chỉ khi lưu thành công mới gọi Feign Client và gửi Real-time
            BookingDto bookingDto = null;
            try {
                bookingDto = bookingFeignClient.getBookingById(savedNotification.getBookingId()).getBody();
            } catch (Exception e) {
                log.error("Feign error: Could not fetch booking {}", savedNotification.getBookingId());
            }

            SalonDto salonDto = loadSalon(savedNotification.getSalonId(), bookingDto);

            NotificationDto notificationDto = NotificationMapper.mapToNotificationDto(
                    savedNotification,
                    bookingDto,
                    salonDto
            );

            // 4. Gửi qua WebSocket (Real-time)
            communicationService.sendNotification(notificationDto);
            
            return notificationDto;

        } catch (DataIntegrityViolationException e) {
            log.error("Lỗi trùng lặp dữ liệu đồng thời cho Booking {}", notification.getBookingId());
            return null;
        }
    }

    // --- Các hàm bên dưới giữ nguyên ---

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
    @Transactional
    public Notification markNotificationAsRead(Long notificationId) {
        Notification notification = getNotificationById(notificationId);
        notification.setWasRead(true);
        return notificationRepository.save(notification);
    }

    @Override
    public List<Notification> getAllNotifications() {
        return notificationRepository.findAll();
    }

    @Override
    @Transactional
    public void deleteNotification(Long notificationId) {
        notificationRepository.deleteById(notificationId);
    }

    private SalonDto loadSalon(Long salonId, BookingDto bookingDto) {
        Long resolvedSalonId = salonId != null ? salonId : (bookingDto != null ? bookingDto.getSalonId() : null);
        if (resolvedSalonId == null) return null;
        try {
            return salonFeignClient.getSalonById(resolvedSalonId).getBody();
        } catch (Exception ignored) {
            return null;
        }
    }
}