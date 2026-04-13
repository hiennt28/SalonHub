package com.example.repository;

import com.example.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    
    // Tìm danh sách thông báo cho khách hàng
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);

    // Tìm danh sách thông báo cho chủ Salon
    List<Notification> findBySalonIdOrderByCreatedAtDesc(Long salonId);

    boolean existsByBookingIdAndType(Long bookingId, String type);
}