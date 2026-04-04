package com.example.scheduler;

import com.example.domain.BookingStatus;
import com.example.model.Booking;
import com.example.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookingScheduler {
    private final BookingRepository bookingRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Scheduled(fixedRate = 30000)
    public void cancelExpiredBookings() {
        LocalDateTime expiryTime = LocalDateTime.now().minusMinutes(1);

        List<Booking> expiredBookings = bookingRepository
            .findByStatusAndCreatedAtBefore(BookingStatus.PENDING, expiryTime);

        log.info("Scheduler chạy - tìm thấy {} booking quá hạn", expiredBookings.size());

        expiredBookings.forEach(booking -> {
            booking.setStatus(BookingStatus.CANCELLED);
            bookingRepository.save(booking);
            log.info("Booking {} đã bị hủy!", booking.getId());

            messagingTemplate.convertAndSend(
                "/topic/booking-cancelled/" + booking.getId(),
                "CANCELLED"
            );
        });
    }
}
