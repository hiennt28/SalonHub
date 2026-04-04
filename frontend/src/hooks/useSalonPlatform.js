import { useEffect, useMemo, useState } from "react";
import { api } from "../api";
import {
  addMinutesToDateTime,
  formatTime,
  hasBookingConflict,
  splitImages,
  toDateTimeString
} from "../lib/formatters";
import { clearAuth, readStoredAuth, saveAuth } from "../lib/storage";

const emptyLoginForm = {
  email: "",
  password: ""
};

const emptySignupForm = {
  firstName: "",
  lastName: "",
  email: "",
  password: "",
  role: "CUSTOMER"
};

const emptySalonForm = {
  name: "",
  address: "",
  phoneNumber: "",
  email: "",
  city: "",
  images: "",
  openTime: "08:00",
  closeTime: "20:00"
};

const emptyCategoryForm = {
  name: "",
  image: ""
};

const emptyServiceForm = {
  name: "",
  description: "",
  price: "",
  duration: "",
  categoryId: "",
  image: ""
};

const emptyBookingForm = {
  date: "",
  startTime: ""
};

function createSessionPayload(response) {
  return {
    jwt: response.jwt,
    refreshToken: response.refreshToken,
    role: response.role
  };
}

export function useSalonPlatform() {
  const [auth, setAuth] = useState(() => readStoredAuth());
  const [profile, setProfile] = useState(null);
  const [activeTab, setActiveTab] = useState("discover");
  const [authMode, setAuthMode] = useState("login");
  const [busyAction, setBusyAction] = useState("");
  const [statusMessage, setStatusMessage] = useState("");
  const [errorMessage, setErrorMessage] = useState("");
  const [loginForm, setLoginForm] = useState(emptyLoginForm);
  const [signupForm, setSignupForm] = useState(emptySignupForm);
  const [cityFilter, setCityFilter] = useState("");
  const [salons, setSalons] = useState([]);
  const [selectedSalon, setSelectedSalon] = useState(null);
  const [selectedCategoryId, setSelectedCategoryId] = useState("");
  const [categories, setCategories] = useState([]);
  const [serviceOfferings, setServiceOfferings] = useState([]);
  const [selectedServiceIds, setSelectedServiceIds] = useState([]);
  const [bookingForm, setBookingForm] = useState(emptyBookingForm);
  const [bookingSlots, setBookingSlots] = useState([]);
  const [customerBookings, setCustomerBookings] = useState([]);
  const [customerNotifications, setCustomerNotifications] = useState([]);
  const [ownerSalon, setOwnerSalon] = useState(null);
  const [ownerBookings, setOwnerBookings] = useState([]);
  const [ownerNotifications, setOwnerNotifications] = useState([]);
  const [ownerReport, setOwnerReport] = useState(null);
  const [salonForm, setSalonForm] = useState(emptySalonForm);
  const [categoryForm, setCategoryForm] = useState(emptyCategoryForm);
  const [serviceForm, setServiceForm] = useState(emptyServiceForm);

  const token = auth?.jwt;
  const role = auth?.role;
  const isAuthenticated = Boolean(token);
  const showOwnerStudio = role === "SALON_OWNER";

  const selectedServices = useMemo(
    () =>
      serviceOfferings.filter((service) => selectedServiceIds.includes(service.id)),
    [serviceOfferings, selectedServiceIds]
  );

  const totalBookingMinutes = useMemo(
    () =>
      selectedServices.reduce(
        (total, service) => total + Number(service.duration || 0),
        0
      ),
    [selectedServices]
  );

  const totalBookingPrice = useMemo(
    () =>
      selectedServices.reduce(
        (total, service) => total + Number(service.price || 0),
        0
      ),
    [selectedServices]
  );

  const computedEndTime = useMemo(() => {
    if (!bookingForm.date || !bookingForm.startTime || !totalBookingMinutes) {
      return "";
    }

    return addMinutesToDateTime(
      bookingForm.date,
      bookingForm.startTime,
      totalBookingMinutes
    );
  }, [bookingForm.date, bookingForm.startTime, totalBookingMinutes]);

  const bookingConflict = useMemo(() => {
    if (!bookingForm.date || !bookingForm.startTime || !computedEndTime) {
      return false;
    }

    return hasBookingConflict(
      toDateTimeString(bookingForm.date, bookingForm.startTime),
      computedEndTime,
      bookingSlots
    );
  }, [bookingForm.date, bookingForm.startTime, computedEndTime, bookingSlots]);

  async function runAction(actionName, callback) {
    setBusyAction(actionName);
    setErrorMessage("");
    setStatusMessage("");

    try {
      await callback();
    } catch (error) {
      setErrorMessage(error.message || "Co loi xay ra.");
    } finally {
      setBusyAction("");
    }
  }

  async function loadSalonCatalog(salonId, categoryId = "") {
    if (!salonId) {
      setCategories([]);
      setServiceOfferings([]);
      return;
    }

    const [catalogCategories, catalogServices] = await Promise.all([
      api.categoriesBySalon(salonId),
      api.serviceOfferingsBySalon(salonId, categoryId || undefined)
    ]);

    setCategories(Array.isArray(catalogCategories) ? catalogCategories : []);
    setServiceOfferings(Array.isArray(catalogServices) ? catalogServices : []);
  }

  async function loadDiscoverSalons(city = cityFilter) {
    const results = city.trim()
      ? await api.searchSalons(city.trim())
      : await api.salons();

    const nextSalons = Array.isArray(results) ? results : [];
    setSalons(nextSalons);

    if (!nextSalons.length) {
      setSelectedSalon(null);
      setCategories([]);
      setServiceOfferings([]);
      return [];
    }

    const nextSelected =
      nextSalons.find((salon) => salon.id === selectedSalon?.id) || nextSalons[0];

    setSelectedSalon(nextSelected);
    return nextSalons;
  }

  async function loadCustomerData(currentToken, currentProfile) {
    if (!currentToken || !currentProfile?.id) {
      setCustomerBookings([]);
      setCustomerNotifications([]);
      return;
    }

    const [bookings, notifications] = await Promise.all([
      api.customerBookings(currentToken),
      api.userNotifications(currentToken, currentProfile.id)
    ]);

    setCustomerBookings(Array.isArray(bookings) ? bookings : []);
    setCustomerNotifications(Array.isArray(notifications) ? notifications : []);
  }

  async function loadOwnerData(currentToken, currentRole) {
    if (!currentToken || currentRole !== "SALON_OWNER") {
      setOwnerSalon(null);
      setOwnerBookings([]);
      setOwnerNotifications([]);
      setOwnerReport(null);
      return;
    }

    try {
      const salon = await api.salonByOwner(currentToken);
      setOwnerSalon(salon);
      setSelectedSalon(salon);
      await loadSalonCatalog(salon.id, selectedCategoryId);

      const [bookings, notifications, report] = await Promise.all([
        api.salonBookings(currentToken),
        api.salonNotifications(currentToken, salon.id),
        api.bookingReport(currentToken)
      ]);

      setOwnerBookings(Array.isArray(bookings) ? bookings : []);
      setOwnerNotifications(Array.isArray(notifications) ? notifications : []);
      setOwnerReport(report);
      setSalonForm({
        name: salon.name || "",
        address: salon.address || "",
        phoneNumber: salon.phoneNumber || "",
        email: salon.email || "",
        city: salon.city || "",
        images: Array.isArray(salon.images) ? salon.images.join(", ") : "",
        openTime: formatTime(salon.openTime),
        closeTime: formatTime(salon.closeTime)
      });

    } catch {
      setOwnerSalon(null);
      setOwnerBookings([]);
      setOwnerNotifications([]);
      setOwnerReport(null);
    }
  }

  async function bootstrap(currentAuth = auth) {
    if (!currentAuth?.jwt) {
      return;
    }

    const [userProfile, nextSalons] = await Promise.all([
      api.profile(currentAuth.jwt),
      loadDiscoverSalons("")
    ]);

    setProfile(userProfile);

    const discoverSalon =
      nextSalons.find((salon) => salon.id === selectedSalon?.id) || nextSalons[0];

    if (discoverSalon) {
      await loadSalonCatalog(discoverSalon.id, selectedCategoryId);
    }

    await Promise.all([
      loadCustomerData(currentAuth.jwt, userProfile),
      loadOwnerData(currentAuth.jwt, currentAuth.role)
    ]);
  }

  async function loadSlotsForDate(salonId, date) {
    if (!salonId || !date) {
      setBookingSlots([]);
      return;
    }

    const slots = await api.bookingSlots(salonId, date);
    setBookingSlots(Array.isArray(slots) ? slots : []);
  }

  useEffect(() => {
    if (!token) {
      return;
    }

    runAction("bootstrap", () => bootstrap(auth));
  }, [token]);

  useEffect(() => {
    if (!selectedSalon?.id) {
      return;
    }

    setSelectedServiceIds([]);
    setBookingForm(emptyBookingForm);
    setBookingSlots([]);
    loadSalonCatalog(selectedSalon.id, selectedCategoryId).catch((error) =>
      setErrorMessage(error.message)
    );
  }, [selectedSalon?.id, selectedCategoryId]);

  useEffect(() => {
    if (!selectedSalon?.id || !bookingForm.date) {
      setBookingSlots([]);
      return;
    }

    loadSlotsForDate(selectedSalon.id, bookingForm.date).catch((error) =>
      setErrorMessage(error.message)
    );
  }, [selectedSalon?.id, bookingForm.date]);

  async function handleLogin(event) {
    event.preventDefault();
    await runAction("login", async () => {
      const response = await api.login(loginForm);
      const nextAuth = createSessionPayload(response);
      saveAuth(nextAuth);
      setAuth(nextAuth);
      setLoginForm(emptyLoginForm);
      setActiveTab(response.role === "SALON_OWNER" ? "studio" : "discover");
      setStatusMessage("Dang nhap thanh cong.");
    });
  }

  async function handleSignup(event) {
    event.preventDefault();
    await runAction("signup", async () => {
      const response = await api.signup(signupForm);
      const nextAuth = createSessionPayload(response);
      saveAuth(nextAuth);
      setAuth(nextAuth);
      setSignupForm(emptySignupForm);
      setActiveTab(response.role === "SALON_OWNER" ? "studio" : "discover");
      setStatusMessage("Tao tai khoan thanh cong.");
    });
  }

  async function handleRefreshSalons() {
    await runAction("refresh-salons", async () => {
      const nextSalons = await loadDiscoverSalons(cityFilter);
      if (nextSalons.length) {
        setStatusMessage(
          cityFilter.trim()
            ? `Da tim thay ${nextSalons.length} salon theo thanh pho.`
            : "Da tai lai danh sach salon."
        );
      }
    });
  }

  async function handleSaveSalon(event) {
    event.preventDefault();
    await runAction("save-salon", async () => {
      const payload = {
        ...salonForm,
        ownerId: ownerSalon?.ownerId || profile?.id,
        images: splitImages(salonForm.images)
      };

      const savedSalon = ownerSalon?.id
        ? await api.updateSalon(token, ownerSalon.id, payload)
        : await api.createSalon(token, payload);

      setOwnerSalon(savedSalon);
      setSelectedSalon(savedSalon);
      setStatusMessage(
        ownerSalon?.id ? "Da cap nhat salon." : "Da tao salon moi."
      );
      await bootstrap(auth);
    });
  }

  async function handleCreateCategory(event) {
    event.preventDefault();
    await runAction("create-category", async () => {
      await api.createCategory(token, categoryForm);
      setCategoryForm(emptyCategoryForm);
      setStatusMessage("Da them category moi.");
      if (ownerSalon?.id) {
        await loadSalonCatalog(ownerSalon.id, selectedCategoryId);
      }
    });
  }

  async function handleDeleteCategory(categoryId) {
    await runAction(`delete-category-${categoryId}`, async () => {
      await api.deleteCategory(token, categoryId);
      setStatusMessage("Da xoa category.");
      if (ownerSalon?.id) {
        if (String(selectedCategoryId) === String(categoryId)) {
          setSelectedCategoryId("");
        }
        await loadSalonCatalog(ownerSalon.id, "");
      }
    });
  }

  async function handleCreateService(event) {
    event.preventDefault();
    await runAction("create-service", async () => {
      await api.createServiceOffering(token, {
        ...serviceForm,
        price: Number(serviceForm.price),
        duration: Number(serviceForm.duration),
        categoryId: Number(serviceForm.categoryId)
      });
      setServiceForm(emptyServiceForm);
      setStatusMessage("Da them service moi.");
      if (ownerSalon?.id) {
        await loadSalonCatalog(ownerSalon.id, selectedCategoryId);
      }
    });
  }

  async function handleCreateBooking(event) {
    event.preventDefault();

    if (!selectedSalon) {
      setErrorMessage("Hay chon salon truoc.");
      return;
    }

    if (!selectedServiceIds.length) {
      setErrorMessage("Hay chon it nhat mot dich vu.");
      return;
    }

    if (!bookingForm.date || !bookingForm.startTime || !computedEndTime) {
      setErrorMessage("Hay dien ngay va gio bat dau.");
      return;
    }

    if (bookingConflict) {
      setErrorMessage("Khung gio nay dang bi trung voi lich da dat.");
      return;
    }

    await runAction("create-booking", async () => {
      const payment = await api.createBooking(token, selectedSalon.id, "STRIPE", {
        startTime: toDateTimeString(bookingForm.date, bookingForm.startTime),
        endTime: computedEndTime,
        serviceOfferingIds: selectedServiceIds
      });

      setSelectedServiceIds([]);
      setBookingForm(emptyBookingForm);
      setBookingSlots([]);
      setStatusMessage(
        payment?.paymentLinkUrl
          ? "Da tao booking. Payment link da mo o tab moi."
          : "Da tao booking thanh cong."
      );

      if (payment?.paymentLinkUrl) {
        window.open(payment.paymentLinkUrl, "_blank", "noopener,noreferrer");
      }

      await loadCustomerData(token, profile);
      if (showOwnerStudio) {
        await loadOwnerData(token, role);
      }
    });
  }

  async function handleMarkNotificationRead(notificationId) {
    await runAction(`read-${notificationId}`, async () => {
      await api.markNotificationRead(token, notificationId);
      await loadCustomerData(token, profile);
      if (showOwnerStudio) {
        await loadOwnerData(token, role);
      }
      setStatusMessage("Da danh dau thong bao da doc.");
    });
  }

  async function handleOwnerBookingStatus(bookingId, status) {
    await runAction(`booking-${bookingId}-${status}`, async () => {
      await api.updateBookingStatus(token, bookingId, status);
      await loadOwnerData(token, role);
      setStatusMessage(`Da cap nhat booking sang ${status}.`);
    });
  }

  function handleSelectSalon(salon) {
    setSelectedSalon(salon);
    setSelectedCategoryId("");
  }

  function handleToggleService(serviceId) {
    setSelectedServiceIds((current) =>
      current.includes(serviceId)
        ? current.filter((id) => id !== serviceId)
        : [...current, serviceId]
    );
  }

  function handleLogout() {
    clearAuth();
    setAuth(null);
    setProfile(null);
    setActiveTab("discover");
    setAuthMode("login");
    setStatusMessage("Da dang xuat.");
    setErrorMessage("");
    setSalons([]);
    setSelectedSalon(null);
    setSelectedCategoryId("");
    setCategories([]);
    setServiceOfferings([]);
    setSelectedServiceIds([]);
    setBookingForm(emptyBookingForm);
    setBookingSlots([]);
    setCustomerBookings([]);
    setCustomerNotifications([]);
    setOwnerSalon(null);
    setOwnerBookings([]);
    setOwnerNotifications([]);
    setOwnerReport(null);
    setSalonForm(emptySalonForm);
    setCategoryForm(emptyCategoryForm);
    setServiceForm(emptyServiceForm);
  }

  return {
    session: {
      authMode,
      isAuthenticated,
      profile,
      role,
      showOwnerStudio,
      loginForm,
      signupForm,
      busyAction,
      statusMessage,
      errorMessage
    },
    discover: {
      cityFilter,
      salons,
      selectedSalon,
      selectedCategoryId,
      categories,
      serviceOfferings,
      selectedServiceIds,
      selectedServices,
      bookingForm,
      bookingSlots,
      totalBookingMinutes,
      totalBookingPrice,
      computedEndTime,
      bookingConflict
    },
    customer: {
      bookings: customerBookings,
      notifications: customerNotifications
    },
    owner: {
      ownerSalon,
      ownerBookings,
      ownerNotifications,
      ownerReport,
      salonForm,
      categoryForm,
      serviceForm
    },
    navigation: {
      activeTab
    },
    actions: {
      setActiveTab,
      setAuthMode,
      setLoginForm,
      setSignupForm,
      handleLogin,
      handleSignup,
      handleLogout,
      setCityFilter,
      handleRefreshSalons,
      handleSelectSalon,
      setSelectedCategoryId,
      handleToggleService,
      setBookingForm,
      handleCreateBooking,
      handleMarkNotificationRead,
      handleOwnerBookingStatus,
      setSalonForm,
      handleSaveSalon,
      setCategoryForm,
      handleCreateCategory,
      handleDeleteCategory,
      setServiceForm,
      handleCreateService
    }
  };
}
