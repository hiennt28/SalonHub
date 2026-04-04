window.SalonHubShell = (() => {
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
        SalonHubAuth.logout("/index.html");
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
                            <a href="/notification.html" class="btn btn-light rounded-pill px-3">
                                <i class="bi bi-bell"></i>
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
    }

    return {
        getDisplayName,
        logout,
        renderNavbar,
        syncProfileQuietly
    };
})();
