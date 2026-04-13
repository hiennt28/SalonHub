package com.example.controller;

import com.example.domain.BookingStatus;
import com.example.domain.PaymentMethod;
import com.example.mapper.BookingMapper;
import com.example.message.BookingEventProducer;
import com.example.message.NotificationEventProducer;
import com.example.model.Booking;
import com.example.payload.dto.BookingDto;
import com.example.payload.dto.BookingRequestDto;
import com.example.payload.dto.BookingSlotDto;
import com.example.payload.dto.SalonDto;
import com.example.payload.dto.SalonReportDto;
import com.example.payload.dto.ServiceOfferingDto;
import com.example.payload.dto.UserDto;
import com.example.service.BookingService;
import com.example.service.client.PaymentFeignClient;
import com.example.service.client.SalonFeignClient;
import com.example.service.client.ServiceOfferingFeignClient;
import com.example.service.client.UserFeignClient;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService bookingService;
    private final SalonFeignClient salonFeignClient;
    private final UserFeignClient userFeignClient;
    private final ServiceOfferingFeignClient serviceOfferingFeignClient;
    private final PaymentFeignClient paymentFeignClient;
    private final BookingEventProducer bookingEventProducer;
    private final NotificationEventProducer notificationEventProducer;

    @PostMapping
    public ResponseEntity<Map<String, String>> createBooking(
            @RequestParam Long salonId,
            @RequestParam PaymentMethod paymentMethod,
            @RequestBody BookingRequestDto bookingRequestDto,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String jwtToken) {

        UserDto userDto = userFeignClient.getUserProfile(jwtToken).getBody();
        SalonDto salonDto = salonFeignClient.getSalonById(salonId).getBody();
        Set<ServiceOfferingDto> serviceOfferingDtoSet = serviceOfferingFeignClient
                .getServiceOfferingsByIds(bookingRequestDto.getServiceOfferingIds()).getBody();

        Booking createdBooking = bookingService.createBooking(
                bookingRequestDto,
                userDto,
                salonDto,
                serviceOfferingDtoSet);

        BookingDto bookingDto = BookingMapper.mapToBookingDto(createdBooking);
        bookingEventProducer.sendPaymentCreateEvent(bookingDto, paymentMethod);
        notificationEventProducer.sendBookingCreatedNotification(
                createdBooking.getId(),
                salonDto.getId(),
                userDto
        );

        return ResponseEntity.accepted().body(Map.of(
                "bookingId", createdBooking.getId().toString(),
                "status", "PENDING"
        ));
    }

    @GetMapping("/customer")
    public ResponseEntity<Set<BookingDto>> getBookingsByCustomer(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String jwtToken
    ) {
        UserDto userDto = userFeignClient.getUserProfile(jwtToken).getBody();
        Set<Booking> bookingSet = bookingService.getBookingsByCustomer(userDto.getId());
        return new ResponseEntity<>(BookingMapper.mapToBookingDtoSet(bookingSet), HttpStatus.OK);
    }

//    @GetMapping("/salon")
//    public ResponseEntity<Set<BookingDto>> getBookingsBySalon(
//            @RequestHeader(HttpHeaders.AUTHORIZATION) String jwtToken
//    ) {
//        SalonDto salonDto = salonFeignClient.getSalonByOwnerAccessToken(jwtToken).getBody();
//        Set<Booking> bookingSet = bookingService.getBookingsBySalon(salonDto.getId());
//        return new ResponseEntity<>(BookingMapper.mapToBookingDtoSet(bookingSet), HttpStatus.OK);
//    }

        @GetMapping("/{bookingId}")
        public ResponseEntity<BookingDto> getBookingById(
                @PathVariable("bookingId") Long bookingId
        ) {
                Booking booking = bookingService.getBookingById(bookingId);
                return new ResponseEntity<>(BookingMapper.mapToBookingDto(booking), HttpStatus.OK);
        }

//    @PatchMapping("/{bookingId}/status")
//    public ResponseEntity<BookingDto> updateBookingStatus(
//            @PathVariable("bookingId") Long bookingId,
//            @RequestParam("status") BookingStatus status,
//            @RequestParam(value = "reason", required = false) String reason,
//            @RequestHeader(HttpHeaders.AUTHORIZATION) String jwtToken
//    ) {
//        Booking booking = bookingService.getBookingById(bookingId);
//        authorizeSalonOwnerAction(booking, jwtToken);
//
//        Booking updatedBooking = updateStatusWithRefundHandling(booking, status);
//        notifyCustomerAfterOwnerStatusChange(booking, status, reason, true);
//        return new ResponseEntity<>(BookingMapper.mapToBookingDto(updatedBooking), HttpStatus.OK);
//    }

//    @GetMapping("/slots/salon/{salonId}/date/{date}")
//    public ResponseEntity<Set<BookingSlotDto>> getBookedSlots(
//            @PathVariable("salonId") Long salonId,
//            @PathVariable("date") LocalDate date
//    ) {
//        Set<Booking> bookings = bookingService.getBookingsByDate(date, salonId);
//        Set<BookingSlotDto> slotDtoSet = bookings.stream()
//                .map(booking -> {
//                    BookingSlotDto slot = new BookingSlotDto();
//                    slot.setStartTime(booking.getStartTime());
//                    slot.setEndTime(booking.getEndTime());
//                    return slot;
//                })
//                .collect(Collectors.toSet());
//
//        return new ResponseEntity<>(slotDtoSet, HttpStatus.OK);
//    }

//    @GetMapping("/report")
//    public ResponseEntity<SalonReportDto> getSalonReport(
//            @RequestHeader(HttpHeaders.AUTHORIZATION) String jwtToken
//    ) {
//        SalonDto salonDto = salonFeignClient.getSalonByOwnerAccessToken(jwtToken).getBody();
//        SalonReportDto report = bookingService.getSalonReport(salonDto.getId());
//        return new ResponseEntity<>(report, HttpStatus.OK);
//    }

        @GetMapping("/{bookingId}/payment-link")
        public ResponseEntity<Map<String, String>> getPaymentLink(
                @PathVariable Long bookingId) {

                Booking booking = bookingService.getBookingById(bookingId);

                if (booking.getPaymentLink() == null) {
                return ResponseEntity.accepted().body(Map.of(
                        "status", "PENDING"
                ));
                }

                return ResponseEntity.ok(Map.of(
                        "status", "READY",
                        "paymentLink", booking.getPaymentLink()
                ));
        }

//    @DeleteMapping("/{bookingId}")
//    public ResponseEntity<Map<String, String>> cancelBooking(
//            @PathVariable Long bookingId,
//            @RequestParam(value = "reason", required = false) String reason,
//            @RequestHeader(HttpHeaders.AUTHORIZATION) String jwtToken
//    ) {
//        Booking booking = bookingService.getBookingById(bookingId);
//        authorizeBookingCancellation(booking, jwtToken);
//
//        if (booking.getStatus().equals(BookingStatus.CANCELLED)) {
//            throw new RuntimeException("Booking is already cancelled!");
//        }
//
//        updateStatusWithRefundHandling(booking, BookingStatus.CANCELLED);
//        notifyCustomerAfterOwnerStatusChange(
//                booking,
//                BookingStatus.CANCELLED,
//                reason,
//                isSalonOwnerAction(booking, jwtToken)
//        );
//
//        return ResponseEntity.ok(Map.of(
//                "message", "Booking cancelled successfully",
//                "bookingId", bookingId.toString()
//        ));
//    }

//    private Booking updateStatusWithRefundHandling(Booking booking, BookingStatus targetStatus) {
//        if (booking.getStatus().equals(targetStatus)) {
//            return booking;
//        }
//
//        BookingStatus previousStatus = booking.getStatus();
//        Booking updatedBooking = bookingService.updateBookingStatus(booking.getId(), targetStatus);
//
//        if (BookingStatus.CANCELLED.equals(targetStatus)
//                && BookingStatus.CONFIRMED.equals(previousStatus)) {
//            try {
//                paymentFeignClient.refundPayment(booking.getId());
//            } catch (Exception e) {
//                bookingService.updateBookingStatus(booking.getId(), previousStatus);
//                String message = e.getMessage() != null ? e.getMessage() : "Unknown refund error";
//                throw new RuntimeException("Unable to cancel booking right now: " + message);
//            }
//        }
//
//        return updatedBooking;
//    }

//    private void authorizeSalonOwnerAction(Booking booking, String jwtToken) {
//        SalonDto ownerSalon = salonFeignClient.getSalonByOwnerAccessToken(jwtToken).getBody();
//        if (ownerSalon == null || !ownerSalon.getId().equals(booking.getSalonId())) {
//            throw new RuntimeException("You are not allowed to update this booking!");
//        }
//    }

//    private void authorizeBookingCancellation(Booking booking, String jwtToken) {
//        UserDto userDto = userFeignClient.getUserProfile(jwtToken).getBody();
//        if (userDto != null && booking.getCustomerId().equals(userDto.getId())) {
//            return;
//        }
//
//        authorizeSalonOwnerAction(booking, jwtToken);
//    }

//    private void notifyCustomerAfterOwnerStatusChange(Booking booking,
//                                                      BookingStatus status,
//                                                      String reason,
//                                                      boolean ownerTriggered) {
//        if (!BookingStatus.CANCELLED.equals(status) || !ownerTriggered) {
//            return;
//        }
//
//        notificationEventProducer.sendBookingCancelledNotification(
//                booking.getId(),
//                booking.getCustomerId(),
//                reason
//        );
//    }

//    private boolean isSalonOwnerAction(Booking booking, String jwtToken) {
//        try {
//            SalonDto ownerSalon = salonFeignClient.getSalonByOwnerAccessToken(jwtToken).getBody();
//            return ownerSalon != null && ownerSalon.getId().equals(booking.getSalonId());
//        } catch (Exception ignored) {
//            return false;
//        }
//    }
}
