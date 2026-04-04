const jsonHeaders = {
  "Content-Type": "application/json"
};

function buildQuery(params = {}) {
  const search = new URLSearchParams();

  Object.entries(params).forEach(([key, value]) => {
    if (value === undefined || value === null || value === "") {
      return;
    }

    if (Array.isArray(value)) {
      value.forEach((item) => search.append(key, item));
      return;
    }

    search.append(key, value);
  });

  const query = search.toString();
  return query ? `?${query}` : "";
}

async function parseResponse(response) {
  const contentType = response.headers.get("content-type") || "";
  if (contentType.includes("application/json")) {
    return response.json();
  }

  const text = await response.text();
  return text ? { message: text } : {};
}

function normalizePayload(payload) {
  if (
    payload &&
    typeof payload === "object" &&
    Object.prototype.hasOwnProperty.call(payload, "data")
  ) {
    return payload.data;
  }

  return payload;
}

export async function apiRequest(path, options = {}) {
  const {
    method = "GET",
    body,
    token,
    params,
    headers = {}
  } = options;

  const response = await fetch(`${path}${buildQuery(params)}`, {
    method,
    headers: {
      ...(body ? jsonHeaders : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...headers
    },
    body: body ? JSON.stringify(body) : undefined
  });

  const payload = await parseResponse(response);

  if (!response.ok) {
    throw new Error(
      payload?.message ||
        payload?.error ||
        payload?.title ||
        `Request failed with status ${response.status}`
    );
  }

  return normalizePayload(payload);
}

export const api = {
  signup: (body) => apiRequest("/auth/signup", { method: "POST", body }),
  login: (body) => apiRequest("/auth/login", { method: "POST", body }),
  profile: (token) => apiRequest("/api/users/profile", { token }),
  salons: () => apiRequest("/api/salons"),
  searchSalons: (city) => apiRequest("/api/salons/search", { params: { city } }),
  salonByOwner: (token) => apiRequest("/api/salons/owner", { token }),
  createSalon: (token, body) =>
    apiRequest("/api/salons", { method: "POST", token, body }),
  updateSalon: (token, salonId, body) =>
    apiRequest(`/api/salons/${salonId}`, { method: "PATCH", token, body }),
  categoriesBySalon: (salonId) => apiRequest(`/api/categories/salon/${salonId}`),
  createCategory: (token, body) =>
    apiRequest("/api/categories/salon-owner", { method: "POST", token, body }),
  deleteCategory: (token, categoryId) =>
    apiRequest(`/api/categories/salon-owner/${categoryId}`, {
      method: "DELETE",
      token
    }),
  serviceOfferingsBySalon: (salonId, categoryId) =>
    apiRequest(`/api/service-offering/salon/${salonId}`, {
      params: { categoryId }
    }),
  createServiceOffering: (token, body) =>
    apiRequest("/api/service-offering/salon-owner", {
      method: "POST",
      token,
      body
    }),
  updateServiceOffering: (token, serviceId, body) =>
    apiRequest(`/api/service-offering/salon-owner/${serviceId}`, {
      method: "PUT",
      token,
      body
    }),
  createBooking: (token, salonId, paymentMethod, body) =>
    apiRequest("/api/bookings", {
      method: "POST",
      token,
      params: { salonId, paymentMethod },
      body
    }),
  customerBookings: (token) => apiRequest("/api/bookings/customer", { token }),
  salonBookings: (token) => apiRequest("/api/bookings/salon", { token }),
  bookingReport: (token) => apiRequest("/api/bookings/report", { token }),
  bookingSlots: (salonId, date) =>
    apiRequest(`/api/bookings/slots/salon/${salonId}/date/${date}`),
  updateBookingStatus: (token, bookingId, status) =>
    apiRequest(`/api/bookings/${bookingId}/status`, {
      method: "PATCH",
      token,
      params: { status }
    }),
  userNotifications: (token, userId) =>
    apiRequest(`/api/notifications/user/${userId}`, { token }),
  salonNotifications: (token, salonId) =>
    apiRequest(`/api/notifications/salon-owner/salon/${salonId}`, { token }),
  markNotificationRead: (token, notificationId) =>
    apiRequest(`/api/notifications/${notificationId}/read`, {
      method: "PUT",
      token
    })
};
