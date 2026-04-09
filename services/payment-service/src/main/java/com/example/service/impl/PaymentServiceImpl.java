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
import com.example.service.client.UserFeignClient;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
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
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {
    private static final String BOOKING_ID_METADATA = "bookingId";
    private static final String PAYMENT_ORDER_ID_METADATA = "paymentOrderId";

    private final PaymentOrderRepository paymentOrderRepository;
    private final BookingEventProducer bookingEventProducer;
    private final NotificationEventProducer notificationEventProducer;
    private final UserFeignClient userFeignClient;

    @Value("${stripe.api.key}")
    private String stripeSecretKey;

    @Value("${stripe.webhook.secret}")
    private String webhookSecret;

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
                    .setClientReferenceId(String.valueOf(savedOrder.getBookingId()))
                    .putMetadata(BOOKING_ID_METADATA, String.valueOf(savedOrder.getBookingId()))
                    .putMetadata(PAYMENT_ORDER_ID_METADATA, String.valueOf(savedOrder.getId()))
                    .setPaymentIntentData(SessionCreateParams.PaymentIntentData.builder()
                            .putMetadata(BOOKING_ID_METADATA, String.valueOf(savedOrder.getBookingId()))
                            .putMetadata(PAYMENT_ORDER_ID_METADATA, String.valueOf(savedOrder.getId()))
                            .build())
                    .setSuccessUrl("http://localhost:3000/payment.html?status=success&bookingId=" + bookingDto.getId())
                    .setCancelUrl("http://localhost:3000/payment.html?status=cancel&bookingId=" + bookingDto.getId())
                    .addLineItem(SessionCreateParams.LineItem.builder()
                            .setQuantity(1L)
                            .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                                    .setCurrency("usd")
                                    .setUnitAmount((long) Math.ceil(savedOrder.getAmount() * 100))
                                    .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                            .setName("Salon Appointment Booking")
                                            .build())
                                    .build())
                            .build())
                    .build();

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
                                        .build())
                                .build())
                        .build())
                .build();

        Session session = Session.create(params);
        return session.getUrl();
    }

//    @Override
//    public boolean proceedPaymentStatus(PaymentOrder paymentOrder,
//                                        String paymentId,
//                                        String paymentLinkId) {
//        if (PaymentStatus.PENDING.equals(paymentOrder.getStatus())) {
//            markPaymentSuccessful(paymentOrder);
//            return true;
//        }
//        return false;
//    }

    @Override
    public void handleWebhook(String payload, String sigHeader) {
        Event event;

        try {
            event = Webhook.constructEvent(payload, sigHeader, webhookSecret);
        } catch (SignatureVerificationException e) {
            throw new RuntimeException("Invalid Stripe webhook signature!");
        }

        String eventType = event.getType();
        String rawJson = event.getDataObjectDeserializer().getRawJson();
        JsonObject jsonObject = JsonParser.parseString(rawJson).getAsJsonObject();

        log.info("Received Stripe webhook event: {}", eventType);

        if ("checkout.session.completed".equals(eventType)) {
            handleCheckoutSessionCompleted(jsonObject);
            return;
        }

        if ("payment_intent.succeeded".equals(eventType)) {
            handleMetadataBasedSuccess(jsonObject);
            return;
        }

        if ("charge.succeeded".equals(eventType)) {
            handleMetadataBasedSuccess(jsonObject);
            return;
        }

        if ("charge.updated".equals(eventType) && isChargeMarkedPaid(jsonObject)) {
            handleMetadataBasedSuccess(jsonObject);
        }
    }

    private void handleCheckoutSessionCompleted(JsonObject jsonObject) {
        PaymentOrder paymentOrder = null;

        if (jsonObject.has("id") && !jsonObject.get("id").isJsonNull()) {
            paymentOrder = paymentOrderRepository.findByPaymentLinkId(jsonObject.get("id").getAsString());
        }

        if (paymentOrder == null
                && jsonObject.has("client_reference_id")
                && !jsonObject.get("client_reference_id").isJsonNull()) {
            paymentOrder = findByBookingId(jsonObject.get("client_reference_id").getAsString());
        }

        if (paymentOrder == null) {
            paymentOrder = findByMetadata(jsonObject);
        }

        markPaymentSuccessful(paymentOrder);
    }

    private void handleMetadataBasedSuccess(JsonObject jsonObject) {
        PaymentOrder paymentOrder = findByMetadata(jsonObject);
        markPaymentSuccessful(paymentOrder);
    }

    private PaymentOrder findByMetadata(JsonObject jsonObject) {
        if (!jsonObject.has("metadata") || jsonObject.get("metadata").isJsonNull()) {
            return null;
        }

        JsonObject metadata = jsonObject.getAsJsonObject("metadata");

        if (metadata.has(PAYMENT_ORDER_ID_METADATA) && !metadata.get(PAYMENT_ORDER_ID_METADATA).isJsonNull()) {
            try {
                Long paymentOrderId = Long.parseLong(metadata.get(PAYMENT_ORDER_ID_METADATA).getAsString());
                return paymentOrderRepository.findById(paymentOrderId).orElse(null);
            } catch (NumberFormatException ignored) {
                // Fall back to bookingId metadata.
            }
        }

        if (metadata.has(BOOKING_ID_METADATA) && !metadata.get(BOOKING_ID_METADATA).isJsonNull()) {
            return findByBookingId(metadata.get(BOOKING_ID_METADATA).getAsString());
        }

        return null;
    }

    private PaymentOrder findByBookingId(String bookingIdRaw) {
        try {
            return paymentOrderRepository.findByBookingId(Long.parseLong(bookingIdRaw));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean isChargeMarkedPaid(JsonObject jsonObject) {
        boolean paid = jsonObject.has("paid")
                && !jsonObject.get("paid").isJsonNull()
                && jsonObject.get("paid").getAsBoolean();
        boolean succeeded = jsonObject.has("status")
                && !jsonObject.get("status").isJsonNull()
                && "succeeded".equalsIgnoreCase(jsonObject.get("status").getAsString());
        return paid || succeeded;
    }

    private void markPaymentSuccessful(PaymentOrder paymentOrder) {
        if (paymentOrder == null) {
            log.warn("Could not map Stripe webhook to any payment order");
            return;
        }

        if (!PaymentStatus.PENDING.equals(paymentOrder.getStatus())) {
            return;
        }

        paymentOrder.setStatus(PaymentStatus.SUCCESS);
        paymentOrderRepository.save(paymentOrder);

        bookingEventProducer.sendBookingUpdateEvent(paymentOrder);
        UserDto customer = null;
        try {
            customer = userFeignClient.getUserById(paymentOrder.getUserId()).getBody();
        } catch (Exception e) {
            log.warn("Could not load customer {} while creating payment success notifications",
                    paymentOrder.getUserId(), e);
        }

        notificationEventProducer.sendCustomerPaymentSuccessNotification(
                paymentOrder.getBookingId(),
                paymentOrder.getUserId()
        );
        notificationEventProducer.sendSalonPaymentSuccessNotification(
                paymentOrder.getBookingId(),
                paymentOrder.getSalonId(),
                resolveCustomerName(customer, paymentOrder.getUserId())
        );

        log.info("Marked payment order {} for booking {} as SUCCESS", paymentOrder.getId(), paymentOrder.getBookingId());
    }

    @Override
    public void refundPayment(Long bookingId) throws StripeException {
        Stripe.apiKey = stripeSecretKey;

        PaymentOrder paymentOrder = paymentOrderRepository.findByBookingId(bookingId);

        if (paymentOrder == null) {
            throw new RuntimeException("No payment found for bookingId: " + bookingId);
        }

        if (PaymentStatus.REFUNDED.equals(paymentOrder.getStatus())) {
            log.info("Payment for booking {} was already refunded", bookingId);
            return;
        }

        Session session = getStripeSession(paymentOrder);

        if (PaymentStatus.PENDING.equals(paymentOrder.getStatus()) && isStripeSessionPaid(session)) {
            paymentOrder.setStatus(PaymentStatus.SUCCESS);
            paymentOrderRepository.save(paymentOrder);
            log.info("Reconciled pending payment order {} for booking {} to SUCCESS before refund",
                    paymentOrder.getId(), bookingId);
        }

        if (!PaymentStatus.SUCCESS.equals(paymentOrder.getStatus())) {
            throw new RuntimeException("No successful payment found for bookingId: " + bookingId);
        }

        String paymentIntentId = session.getPaymentIntent();
        if (paymentIntentId == null || paymentIntentId.isBlank()) {
            throw new RuntimeException("No Stripe payment intent found for bookingId: " + bookingId);
        }

        RefundCreateParams params = RefundCreateParams.builder()
                .setPaymentIntent(paymentIntentId)
                .build();

        try {
            Refund.create(params);
        } catch (StripeException e) {
            if ("charge_already_refunded".equalsIgnoreCase(e.getCode())) {
                log.info("Stripe charge for booking {} was already refunded. Reconciling local payment state.",
                        bookingId);
            } else {
                throw e;
            }
        }

        paymentOrder.setStatus(PaymentStatus.REFUNDED);
        paymentOrderRepository.save(paymentOrder);
    }

    private Session getStripeSession(PaymentOrder paymentOrder) throws StripeException {
        if (paymentOrder.getPaymentLinkId() == null || paymentOrder.getPaymentLinkId().isBlank()) {
            throw new RuntimeException("No Stripe checkout session found for bookingId: " + paymentOrder.getBookingId());
        }

        return Session.retrieve(paymentOrder.getPaymentLinkId());
    }

    private boolean isStripeSessionPaid(Session session) {
        return "paid".equalsIgnoreCase(session.getPaymentStatus())
                || "complete".equalsIgnoreCase(session.getStatus());
    }

    private String resolveCustomerName(UserDto customer, Long userId) {
        if (customer != null) {
            if (customer.getFullName() != null && !customer.getFullName().isBlank()) {
                return customer.getFullName();
            }
            if (customer.getEmail() != null && !customer.getEmail().isBlank()) {
                return customer.getEmail();
            }
        }

        return "Khách hàng #" + userId;
    }
}
