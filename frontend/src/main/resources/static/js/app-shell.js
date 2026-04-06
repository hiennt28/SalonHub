window.SalonHubShell = (() => {
    const API_GATEWAY = "http://localhost:5000";
    let notificationBadgeIntervalId = null;

    function escapeHtml(value) {
        return String(value ?? "")
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }

    function getDisplayName() {
        const cached = SalonHubAuth.getCachedUser();
        const fullName = SalonHubAuth.repairUtf8Text(cached.fullName)?.trim();
        if (fullName) {
            return fullName;
        }

        const email = SalonHubAuth.repairUtf8Text(cached.email)?.trim();
        if (email) {
            return email.split("@")[0];
        }

        return "Tài khoản";
    }

    async function syncProfileQuietly() {
        try {
            await SalonHubAuth.syncUserProfile();
        } catch (_) {
            // Keep cached session if profile sync is temporarily unavailable.
        }
    }

    function logout() {
        stopNotificationBadgeSync();
        SalonHubAuth.logout("/index.html");
    }

    async function fetchOwnerSalonId() {
        const response = await fetch(`${API_GATEWAY}/api/salons/owner`, {
            headers: {
                Authorization: `Bearer ${SalonHubAuth.getToken()}`
            }
        });

        if (!response.ok) {
            throw new Error("Khong lay duoc salon cua chu tiem.");
        }

        const salon = await response.json();
        return salon?.id ?? null;
    }

    async function fetchUnreadNotificationCount() {
        const token = SalonHubAuth.getToken();
        const role = SalonHubAuth.getUserRole();
        const userId = SalonHubAuth.getUserId();

        if (!token) {
            return 0;
        }

        let endpoint = null;
        if (role === "SALON_OWNER") {
            const salonId = await fetchOwnerSalonId();
            if (!salonId) {
                return 0;
            }
            endpoint = `${API_GATEWAY}/api/notifications/salon-owner/salon/${salonId}`;
        } else if (userId) {
            endpoint = `${API_GATEWAY}/api/notifications/user/${userId}`;
        }

        if (!endpoint) {
            return 0;
        }

        const response = await fetch(endpoint, {
            headers: {
                Authorization: `Bearer ${token}`
            }
        });

        if (!response.ok) {
            throw new Error("Khong the tai thong bao.");
        }

        const notifications = await response.json();
        return Array.isArray(notifications)
            ? notifications.filter((notification) => !notification.wasRead).length
            : 0;
    }

    function updateNotificationBadge(count) {
        const badge = document.getElementById("navbar-notification-badge");
        if (!badge) {
            return;
        }

        if (!count) {
            badge.classList.add("d-none");
            badge.textContent = "0";
            return;
        }

        badge.classList.remove("d-none");
        badge.textContent = String(count);
    }

    async function refreshNotificationBadge() {
        try {
            const unreadCount = await fetchUnreadNotificationCount();
            updateNotificationBadge(unreadCount);
        } catch (_) {
            updateNotificationBadge(0);
        }
    }

    function stopNotificationBadgeSync() {
        if (notificationBadgeIntervalId) {
            clearInterval(notificationBadgeIntervalId);
            notificationBadgeIntervalId = null;
        }
    }

    function startNotificationBadgeSync() {
        stopNotificationBadgeSync();
        refreshNotificationBadge();
        notificationBadgeIntervalId = setInterval(refreshNotificationBadge, 15000);
    }

    function renderNavbar(targetId = "app-navbar") {
        const mount = document.getElementById(targetId);
        if (!mount) {
            return;
        }

        const isLoggedIn = !!SalonHubAuth.getToken();
        const displayName = escapeHtml(getDisplayName());

        mount.innerHTML = `
            <nav class="navbar sticky-top bg-white border-bottom shadow-sm">
                <div class="container d-flex justify-content-between align-items-center">
                    <a class="navbar-brand fw-bold fs-3" href="/index.html">
                        <i class="bi bi-stars text-danger"></i> SalonHub
                    </a>
                    <div class="d-flex align-items-center gap-3">
                        ${isLoggedIn ? `
                            <a href="/notification.html" class="btn btn-light rounded-pill px-3 position-relative">
                                <i class="bi bi-bell"></i>
                                <span id="navbar-notification-badge" class="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-danger d-none">0</span>
                            </a>
                            <div class="dropdown">
                                <button class="btn btn-outline-dark rounded-pill px-3 dropdown-toggle d-flex align-items-center gap-2" type="button" data-bs-toggle="dropdown" aria-expanded="false">
                                    <i class="bi bi-person-circle"></i>
                                    <span>${displayName}</span>
                                </button>
                                <ul class="dropdown-menu dropdown-menu-end shadow border-0">
                                    <li><a class="dropdown-item" href="/profile.html">Thông tin cá nhân</a></li>
                                    <li><a class="dropdown-item" href="/my-bookings.html">Lịch hẹn của tôi</a></li>
                                    <li><a class="dropdown-item" href="/notification.html">Thông báo</a></li>
                                    <li><hr class="dropdown-divider"></li>
                                    <li><a class="dropdown-item text-danger" href="#" onclick="SalonHubShell.logout(); return false;">Đăng xuất</a></li>
                                </ul>
                            </div>
                        ` : `
                            <a href="/login.html" class="btn btn-outline-dark rounded-pill px-4 fw-bold">
                                <i class="bi bi-person-circle me-2"></i> Đăng nhập
                            </a>
                        `}
                    </div>
                </div>
            </nav>
        `;

        if (isLoggedIn) {
            startNotificationBadgeSync();
        } else {
            stopNotificationBadgeSync();
        }
    }

    return {
        getDisplayName,
        logout,
        renderNavbar,
        syncProfileQuietly,
        refreshNotificationBadge
    };
})();
