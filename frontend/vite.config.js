import { defineConfig, loadEnv } from "vite";
import react from "@vitejs/plugin-react";

function buildProxy(target) {
  return {
    target,
    changeOrigin: true,
    secure: false
  };
}

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), "");
  const gatewayTarget = env.VITE_GATEWAY_TARGET;

  if (gatewayTarget) {
    const gatewayProxy = buildProxy(gatewayTarget);

    return {
      plugins: [react()],
      server: {
        host: "0.0.0.0",
        port: 3000,
        proxy: {
          "/auth": gatewayProxy,
          "/api": gatewayProxy
        }
      }
    };
  }

  const userTarget = env.VITE_USER_SERVICE_TARGET || "http://localhost:5001";
  const salonTarget = env.VITE_SALON_SERVICE_TARGET || "http://localhost:5002";
  const categoryTarget = env.VITE_CATEGORY_SERVICE_TARGET || "http://localhost:5003";
  const offeringTarget =
    env.VITE_SERVICE_OFFERING_SERVICE_TARGET || "http://localhost:5004";
  const bookingTarget = env.VITE_BOOKING_SERVICE_TARGET || "http://localhost:5005";
  const paymentTarget = env.VITE_PAYMENT_SERVICE_TARGET || "http://localhost:5006";
  const notificationTarget =
    env.VITE_NOTIFICATION_SERVICE_TARGET || "http://localhost:5007";
  const reviewTarget = env.VITE_REVIEW_SERVICE_TARGET || "http://localhost:5008";

  return {
    plugins: [react()],
    server: {
      host: "0.0.0.0",
      port: 3000,
      proxy: {
        "/auth": buildProxy(userTarget),
        "/api/users": buildProxy(userTarget),
        "/api/admin/users": buildProxy(userTarget),
        "/api/salons": buildProxy(salonTarget),
        "/api/admin/salons": buildProxy(salonTarget),
        "/api/categories": buildProxy(categoryTarget),
        "/api/service-offering": buildProxy(offeringTarget),
        "/api/bookings": buildProxy(bookingTarget),
        "/api/payments": buildProxy(paymentTarget),
        "/api/notifications": buildProxy(notificationTarget),
        "/api/reviews": buildProxy(reviewTarget)
      }
    }
  };
});
