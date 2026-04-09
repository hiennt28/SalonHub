package com.ApiGateway.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    private ResponseEntity<Map<String, String>> createResponse(String message) {
        Map<String, String> response = new HashMap<>();
        response.put("message", message);
        response.put("status", "SERVICE_UNAVAILABLE");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
    }

    @GetMapping("/booking-service")
    public ResponseEntity<Map<String, String>> bookingFallback() {
        return createResponse("Hệ thống đặt lịch hiện không khả dụng. Vui lòng thử lại sau vài phút.");
    }

    @GetMapping("/user-service")
    public ResponseEntity<Map<String, String>> userFallback() {
        return createResponse("Dịch vụ tài khoản đang gặp sự cố. Bạn vẫn có thể xem thông tin chung nhưng không thể đăng nhập/thay đổi thông tin.");
    }

    @GetMapping("/salon-service")
    public ResponseEntity<Map<String, String>> salonFallback() {
        return createResponse("Không thể tải danh sách Salon lúc này. Dữ liệu đang được bảo trì.");
    }

    @GetMapping("/payment-service")
    public ResponseEntity<Map<String, String>> paymentFallback() {
        return createResponse("Cổng thanh toán Stripe đang phản hồi chậm. Đừng lo lắng, giao dịch của bạn sẽ được xử lý sớm.");
    }

    @GetMapping("/notification-service")
    public ResponseEntity<Map<String, String>> notificationFallback() {
        return createResponse("Hệ thống thông báo Real-time tạm ngắt kết nối. Bạn có thể kiểm tra thông báo thủ công bằng cách load lại trang.");
    }

    @GetMapping("/category-service")
    public ResponseEntity<Map<String, String>> categoryFallback() {
        return createResponse("Không thể lấy danh mục dịch vụ. Vui lòng chọn dịch vụ mặc định.");
    }


    @GetMapping("/service-offering")
    public ResponseEntity<Map<String, String>> offeringFallback() {
        return createResponse("Không thể lấy bảng giá dịch vụ. Vui lòng liên hệ hotline để được tư vấn.");
    }
}