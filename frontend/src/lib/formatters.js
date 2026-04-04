export function splitImages(value) {
  return value
    .split(",")
    .map((item) => item.trim())
    .filter(Boolean);
}

export function toDateTimeString(date, time) {
  return `${date}T${time}:00`;
}

export function addMinutesToDateTime(date, time, minutes) {
  const base = new Date(`${date}T${time}:00`);
  const next = new Date(base.getTime() + minutes * 60 * 1000);
  const nextDate = `${next.getFullYear()}-${String(next.getMonth() + 1).padStart(
    2,
    "0"
  )}-${String(next.getDate()).padStart(2, "0")}`;
  const nextTime = `${String(next.getHours()).padStart(2, "0")}:${String(
    next.getMinutes()
  ).padStart(2, "0")}`;

  return `${nextDate}T${nextTime}:00`;
}

export function formatCurrency(value) {
  return new Intl.NumberFormat("vi-VN", {
    style: "currency",
    currency: "VND",
    maximumFractionDigits: 0
  }).format(Number(value || 0));
}

export function formatDateTime(value) {
  if (!value) {
    return "-";
  }

  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }

  return new Intl.DateTimeFormat("vi-VN", {
    dateStyle: "medium",
    timeStyle: "short"
  }).format(date);
}

export function formatTime(value) {
  if (!value) {
    return "-";
  }

  return String(value).slice(0, 5);
}

export function getRoleLabel(role) {
  return (
    {
      CUSTOMER: "Khach hang",
      SALON_OWNER: "Chu salon",
      ADMIN: "Admin"
    }[role] || role
  );
}

export function hasBookingConflict(startDateTime, endDateTime, slots) {
  if (!startDateTime || !endDateTime || !slots.length) {
    return false;
  }

  const start = new Date(startDateTime).getTime();
  const end = new Date(endDateTime).getTime();

  return slots.some((slot) => {
    const slotStart = new Date(slot.startTime).getTime();
    const slotEnd = new Date(slot.endTime).getTime();
    return start < slotEnd && end > slotStart;
  });
}
