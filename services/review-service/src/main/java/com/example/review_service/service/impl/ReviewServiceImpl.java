package com.example.review_service.service.impl;

import com.example.review_service.domain.BookingStatus;
import com.example.review_service.payload.dto.BookingDto;
import com.example.review_service.model.Review;
import com.example.review_service.payload.dto.SalonDto;
import com.example.review_service.payload.dto.UserDto;
import com.example.review_service.payload.request.ReviewRequest;
import com.example.review_service.repository.ReviewRepository;
import com.example.review_service.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {
    private final ReviewRepository reviewRepository;

    @Override
    public Review createReview(ReviewRequest request,
                               UserDto userDto,
                               SalonDto salonDto,
                               Set<BookingDto> bookings) {
        validateReviewRequest(request);

        boolean hasConfirmedBooking = bookings != null && bookings.stream()
                .anyMatch(booking -> salonDto.getId().equals(booking.getSalonId())
                        && BookingStatus.CONFIRMED.equals(booking.getStatus())
                        && booking.getEndTime() != null
                        && !booking.getEndTime().isAfter(LocalDateTime.now()));

        if (!hasConfirmedBooking) {
            throw new RuntimeException("Only customers who already completed a confirmed booking can review this salon!");
        }

        boolean alreadyReviewed = reviewRepository.findBySalonId(salonDto.getId()).stream()
                .anyMatch(review -> userDto.getId().equals(review.getUserId()));
        if (alreadyReviewed) {
            throw new RuntimeException("You have already reviewed this salon!");
        }

        Review review = new Review();
        review.setText(request.getText().trim());
        review.setRating(request.getRating());
        review.setSalonId(salonDto.getId());
        review.setUserId(userDto.getId());

        return reviewRepository.save(review);
    }

    @Override
    public List<Review> getReviewsBySalonId(Long salonId) {
        return reviewRepository.findBySalonId(salonId);
    }

    @Override
    public Review updateReview(ReviewRequest request, Long reviewId, Long userId) {
        validateReviewRequest(request);

        Review review = getReviewById(reviewId);
        if (!review.getUserId().equals(userId)) {
            throw new RuntimeException("User doesn't have permission to update this review!");
        }
        review.setText(request.getText().trim());
        review.setRating(request.getRating());
        return reviewRepository.save(review);
    }

    @Override
    public void deleteReview(Long reviewId, Long userId) {
        Review review = getReviewById(reviewId);
        if (!review.getUserId().equals(userId)) {
            throw new RuntimeException("User doesn't have permission to delete this review!");
        }
        reviewRepository.deleteById(reviewId);
    }

    private Review getReviewById(Long id) {
        return reviewRepository.findById(id).orElseThrow();
    }

    private void validateReviewRequest(ReviewRequest request) {
        if (request == null || request.getText() == null || request.getText().trim().isEmpty()) {
            throw new RuntimeException("Review text is required.");
        }

        if (request.getRating() == null || request.getRating() < 1 || request.getRating() > 5) {
            throw new RuntimeException("Review rating must be between 1 and 5.");
        }
    }

}
