package com.example.review_service.service;

import com.example.review_service.model.Review;
import com.example.review_service.payload.dto.BookingDto;
import com.example.review_service.payload.dto.SalonDto;
import com.example.review_service.payload.dto.UserDto;
import com.example.review_service.payload.request.ReviewRequest;

import java.util.List;
import java.util.Set;

public interface ReviewService {
    Review createReview(ReviewRequest request,
                        UserDto userDto,
                        SalonDto salonDto,
                        Set<BookingDto> bookings);

    List<Review> getReviewsBySalonId(Long salonId);

    Review updateReview(ReviewRequest request,
                        Long reviewId,
                        Long userId);

    void deleteReview(Long reviewId, Long userId);
}
