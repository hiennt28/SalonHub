package com.example.event;

import com.example.domain.PaymentMethod;
import com.example.payload.dto.BookingDto;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Data;
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentCreateEvent {
    private BookingDto bookingDto;
    private PaymentMethod paymentMethod;
}
