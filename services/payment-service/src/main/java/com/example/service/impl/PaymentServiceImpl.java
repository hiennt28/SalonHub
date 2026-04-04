package com.example.service.impl;

import com.example.domain.PaymentMethod;
import com.example.domain.PaymentStatus;
import com.example.message.BookingEventProducer;
import com.example.message.NotificationEventProducer;
import com.example.model.PaymentOrder;
import com.example.payload.dto.BookingDto;
import com.example.payload.dto.UserDto;
import com.example.payload.response.PaymentLinkResponse;
import com.example.repository.PaymentOrderRepository;
import com.example.service.PaymentService;
import com.stripe.Stripe;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.Refund;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import com.stripe.param.RefundCreateParams;
import com.stripe.param.checkout.SessionCreateParams;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {
    private final PaymentOrderRepository paymentOrderRepository;
    private final BookingEventProducer bookingEventProducer;
    private final NotificationEventProducer notificationEventProducer;

    @Value("${stripe.api.key}")
    private String stripeSecretKey;

    @Override
    public PaymentLinkResponse createOrder(UserDto userDto,
                                           BookingDto bookingDto,
                                           PaymentMethod paymentMethod) throws StripeException {
        PaymentOrder paymentOrder = new PaymentOrder();
        paymentOrder.setAmount(bookingDto.getTotalPrice());
        paymentOrder.setPaymentMethod(paymentMethod);
        paymentOrder.setSalonId(bookingDto.getSalonId());
        paymentOrder.setBookingId(bookingDto.getId());
        paymentOrder.setUserId(bookingDto.getCustomerId());

        PaymentOrder savedOrder = paymentOrderRepository.save(paymentOrder);

        PaymentLinkResponse paymentLinkResponse = new PaymentLinkResponse();

        if (paymentMethod.equals(PaymentMethod.STRIPE)) {
            Stripe.apiKey = stripeSecretKey;

            SessionCreateParams params = SessionCreateParams.builder()
                .addPaymentMethodType(SessionCreateParams.PaymentMethodType.CARD)
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl("http://localhost:3000/payment-success/" + savedOrder.getId())
                .setCancelUrl("http://localhost:3000/payment-cancel")
                .addLineItem(SessionCreateParams.LineItem.builder()
                    .setQuantity(1L)
                    .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                        .setCurrency("usd")
                        .setUnitAmount((long) Math.ceil(savedOrder.getAmount() * 100))
                        .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                            .setName("Salon Appointment Booking")
                            .build()).build()).build()).build();

            Session session = Session.create(params);
            paymentLinkResponse.setPaymentLinkUrl(session.getUrl());
            paymentLinkResponse.setPaymentLinkId(session.getId());
            savedOrder.setPaymentLinkId(session.getId());
            paymentOrderRepository.save(savedOrder);
        }
        return paymentLinkResponse;
    }

    @Override
    public PaymentOrder getPaymentOrderById(Long id) {
        return paymentOrderRepository.findById(id).orElseThrow(
                () -> new RuntimeException("Payment order was not found!")
        );
    }

    @Override
    public PaymentOrder getPaymentOrderByPaymentId(String paymentId) {
        return paymentOrderRepository.findByPaymentLinkId(paymentId);
    }

    @Override
    public String createStripePaymentLink(UserDto userDto,
                                          Double amount,
                                          Long orderId) throws StripeException {
        Stripe.apiKey = stripeSecretKey;

        SessionCreateParams params = SessionCreateParams.builder()
                .addPaymentMethodType(SessionCreateParams.PaymentMethodType.CARD)
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl("http://localhost:3000/payment-success/" + orderId)
                .setCancelUrl("http://localhost:3000/payment-cancel")
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency("usd")
                                .setUnitAmount((long) Math.ceil(amount * 100))
                                .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName("Salon Appointment Booking")
                                        .build()).build()).build()).build();

        Session session = Session.create(params);
        return session.getUrl();
    }

    @Override
    public boolean proceedPaymentStatus(PaymentOrder paymentOrder,
                                        String paymentId,
                                        String paymentLinkId) {
        if (paymentOrder.getStatus().equals(PaymentStatus.PENDING)) {
            bookingEventProducer.sendBookingUpdateEvent(paymentOrder);
            notificationEventProducer.sendNotificationCreateEvent(
                    paymentOrder.getBookingId(),
                    paymentOrder.getUserId(),
                    paymentOrder.getSalonId()
            );

            paymentOrder.setStatus(PaymentStatus.SUCCESS);
            paymentOrderRepository.save(paymentOrder);
            return true;
        }
        return false;
    }

    @Value("${stripe.webhook.secret}")
    private String webhookSecret;

    @Override
    public void handleWebhook(String payload, String sigHeader) {
        Event event;

        // 1. Verify chữ ký từ Stripe
        try {
            event = Webhook.constructEvent(payload, sigHeader, webhookSecret);
        } catch (SignatureVerificationException e) {
            throw new RuntimeException("Invalid Stripe webhook signature!");
        }

        //2. Chỉ xử lý khi thanh toán thực sự thành công
        if ("checkout.session.completed".equals(event.getType())) {

            String rawJson = event.getDataObjectDeserializer().getRawJson();
            JsonObject jsonObject = JsonParser.parseString(rawJson).getAsJsonObject();
            String sessionId = jsonObject.get("id").getAsString();

            PaymentOrder paymentOrder = getPaymentOrderByPaymentId(sessionId);

            if (!paymentOrder.getStatus().equals(PaymentStatus.PENDING)) return;

            paymentOrder.setStatus(PaymentStatus.SUCCESS);
            paymentOrderRepository.save(paymentOrder);

            bookingEventProducer.sendBookingUpdateEvent(paymentOrder);
            notificationEventProducer.sendNotificationCreateEvent(
                paymentOrder.getBookingId(),
                paymentOrder.getUserId(),
                paymentOrder.getSalonId()
            );
        }
    }

    @Override
    public void refundPayment(Long bookingId) throws StripeException {
        Stripe.apiKey = stripeSecretKey;

        // Tìm PaymentOrder theo bookingId
        PaymentOrder paymentOrder = paymentOrderRepository.findByBookingId(bookingId);

        if (paymentOrder == null || !paymentOrder.getStatus().equals(PaymentStatus.SUCCESS)) {
            throw new RuntimeException("No successful payment found for bookingId: " + bookingId);
        }

        // Lấy paymentIntent từ Stripe session
        Session session = Session.retrieve(paymentOrder.getPaymentLinkId());
        String paymentIntentId = session.getPaymentIntent();

        // Tạo refund
        RefundCreateParams params = RefundCreateParams.builder()
            .setPaymentIntent(paymentIntentId)
            .build();

        Refund.create(params);

        // Cập nhật status
        paymentOrder.setStatus(PaymentStatus.FAILED);
        paymentOrderRepository.save(paymentOrder);
    }
}
