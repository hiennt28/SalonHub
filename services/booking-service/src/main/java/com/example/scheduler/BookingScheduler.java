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
import java.util.stream.Stream;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookingScheduler {
    private final BookingRepository bookingRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Scheduled(fixedRate = 30000)
    public void cancelExpiredBookings() {
        // Hủy PENDING chưa có payment link sau 1 phút (Payment Service down)
        LocalDateTime pendingExpiry = LocalDateTime.now().minusMinutes(1);
        List<Booking> expiredPending = bookingRepository
            .findByStatusAndPaymentLinkIsNullAndCreatedAtBefore(
                BookingStatus.PENDING, pendingExpiry);

        // Hủy PENDING đã có payment link sau 15 phút (user không thanh toán)
        LocalDateTime awaitingExpiry = LocalDateTime.now().minusMinutes(15);
        List<Booking> expiredAwaiting = bookingRepository
            .findByStatusAndPaymentLinkIsNotNullAndCreatedAtBefore(
                BookingStatus.PENDING, awaitingExpiry);

        Stream.concat(expiredPending.stream(), expiredAwaiting.stream())
            .forEach(booking -> {
                booking.setStatus(BookingStatus.CANCELLED);
                bookingRepository.save(booking);
                log.info("Booking {} đã bị hủy do timeout!", booking.getId());
                messagingTemplate.convertAndSend(
                    "/topic/booking-cancelled/" + booking.getId(),
                    "CANCELLED"
                );
            });
    }
}
