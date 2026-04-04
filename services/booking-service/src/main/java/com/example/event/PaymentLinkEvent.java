package com.example.event;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Data;
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentLinkEvent {
    private Long bookingId;
    private String paymentLink;
}
