package com.example.review_service.service.client;

import com.example.review_service.payload.dto.BookingDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.Set;

@FeignClient(name = "booking-service", path = "/api/bookings")
public interface BookingFeignClient {
    @GetMapping("/customer")
    ResponseEntity<Set<BookingDto>> getBookingsByCustomer(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    );
}
