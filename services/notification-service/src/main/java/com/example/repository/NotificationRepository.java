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

    /**
     * KIỂM TRA ĐỘC ĐẲNG (IDEMPOTENCY)
     * Giúp xác định xem một thông báo cụ thể cho một lịch hẹn đã tồn tại chưa.
     * 
     * @param bookingId ID của lịch hẹn
     * @param type Loại thông báo (VD: PAYMENT_SUCCESS, BOOKING_CANCELLED)
     * @return true nếu đã tồn tại thông báo này rồi
     */
    boolean existsByBookingIdAndType(Long bookingId, String type);
}