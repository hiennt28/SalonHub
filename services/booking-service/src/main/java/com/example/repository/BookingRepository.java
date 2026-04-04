package com.example.repository;

import com.example.domain.BookingStatus;
import com.example.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    Set<Booking> findByCustomerId(Long customerId);

    Set<Booking> findBySalonId(Long salonId);

    List<Booking> findByStatusAndCreatedAtBefore(BookingStatus status, LocalDateTime time);
    List<Booking> findByStatusAndPaymentLinkIsNullAndCreatedAtBefore(BookingStatus status, LocalDateTime time);
    List<Booking> findByStatusAndPaymentLinkIsNotNullAndCreatedAtBefore(BookingStatus status, LocalDateTime time);
}
