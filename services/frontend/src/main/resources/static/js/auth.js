window.SalonHubAuth = (() => {
    const API_GATEWAY = "http://localhost:5000";

    function getToken() {
        return localStorage.getItem("token");
    }

    function getRefreshToken() {
        return localStorage.getItem("refresh_token");
    }

    function getUserId() {
        return localStorage.getItem("userId");
    }

    function getUserRole() {
        return localStorage.getItem("userRole");
    }

    function getUserEmail() {
        return localStorage.getItem("userEmail");
    }

    function getFullName() {
        return localStorage.getItem("fullName");
    }

    function getPhone() {
        return localStorage.getItem("phone");
    }

    function clearSession() {
        localStorage.removeItem("token");
        localStorage.removeItem("refresh_token");
        localStorage.removeItem("userId");
        localStorage.removeItem("userRole");
        localStorage.removeItem("userEmail");
        localStorage.removeItem("fullName");
        localStorage.removeItem("phone");
    }

    function saveSession({ token, refreshToken, user, role, fallbackUser }) {
        localStorage.setItem("token", token);

        if (refreshToken) {
            localStorage.setItem("refresh_token", refreshToken);
        }

        if (user?.id != null) {
            localStorage.setItem("userId", user.id);
        }

        if (user?.role) {
            localStorage.setItem("userRole", user.role);
        } else if (role) {
            localStorage.setItem("userRole", role);
        } else if (fallbackUser?.role) {
            localStorage.setItem("userRole", fallbackUser.role);
        }

        if (user?.email) {
            localStorage.setItem("userEmail", user.email);
        } else if (fallbackUser?.email) {
            localStorage.setItem("userEmail", fallbackUser.email);
        }

        if (user?.fullName) {
            localStorage.setItem("fullName", user.fullName);
        } else if (fallbackUser?.fullName) {
            localStorage.setItem("fullName", fallbackUser.fullName);
        }

        if (user?.phone) {
            localStorage.setItem("phone", user.phone);
        } else if (fallbackUser?.phone) {
            localStorage.setItem("phone", fallbackUser.phone);
        }
    }

    function getCachedUser() {
        return {
            id: getUserId(),
            role: getUserRole(),
            email: getUserEmail(),
            fullName: getFullName(),
            phone: getPhone()
        };
    }

    function getCurrentRelativeUrl() {
        return `${window.location.pathname}${window.location.search}`;
    }

    function sanitizeRedirect(redirect) {
        if (!redirect) {
            return null;
        }

        if (!redirect.startsWith("/") || redirect.startsWith("//")) {
            return null;
        }

        return redirect;
    }

    function getRedirectAfterLogin() {
        const redirect = new URLSearchParams(window.location.search).get("redirect");
        return sanitizeRedirect(redirect);
    }

    function redirectToLogin(redirectUrl = getCurrentRelativeUrl()) {
        const safeRedirect = sanitizeRedirect(redirectUrl) || "/";
        window.location.href = `/login.html?redirect=${encodeURIComponent(safeRedirect)}`;
    }

    async function fetchUserProfile(token = getToken()) {
        if (!token) {
            throw new Error("Thiếu access token.");
        }

        const response = await fetch(`${API_GATEWAY}/api/users/profile`, {
            headers: {
                Authorization: `Bearer ${token}`
            }
        });

        if (!response.ok) {
            let message = "Không lấy được thông tin người dùng.";

            try {
                const payload = await response.json();
                message = payload?.message || payload?.error || payload?.data?.message || message;
            } catch (_) {
                // Keep default message when backend returns no JSON body.
            }

            throw new Error(message);
        }

        return response.json();
    }

    async function syncUserProfile() {
        const token = getToken();
        if (!token) {
            return null;
        }

        const profile = await fetchUserProfile(token);
        saveSession({
            token,
            refreshToken: getRefreshToken(),
            user: profile,
            role: profile?.role || getUserRole()
        });
        return profile;
    }

    async function finalizeAuth(response, fallbackUser = null) {
        let payload = null;
        try {
            payload = await response.json();
        } catch (_) {
            payload = null;
        }

        if (!response.ok || !payload?.data?.jwt) {
            const message = payload?.message || payload?.data?.message || "Đăng nhập thất bại.";
            throw new Error(message);
        }

        const token = payload.data.jwt;
        const refreshToken = payload.data.refresh_token;

        let profile = null;
        try {
            profile = await fetchUserProfile(token);
        } catch (_) {
            profile = null;
        }

        saveSession({
            token,
            refreshToken,
            user: profile,
            role: payload.data.role,
            fallbackUser
        });

        return {
            auth: payload.data,
            user: profile
        };
    }

    async function login(email, password) {
        const response = await fetch(`${API_GATEWAY}/auth/login`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({ email, password })
        });

        return finalizeAuth(response, {
            email
        });
    }

    async function signup(signupData) {
        const response = await fetch(`${API_GATEWAY}/auth/signup`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(signupData)
        });

        return finalizeAuth(response, {
            email: signupData.email,
            fullName: `${signupData.firstName || ""} ${signupData.lastName || ""}`.trim(),
            role: signupData.role
        });
    }

    function requireLogin(redirectUrl = getCurrentRelativeUrl()) {
        if (getToken()) {
            return true;
        }

        redirectToLogin(redirectUrl);
        return false;
    }

    function logout(redirectUrl = "/index.html") {
        clearSession();
        window.location.href = redirectUrl;
    }

    return {
        API_GATEWAY,
        clearSession,
        fetchUserProfile,
        getCachedUser,
        getRedirectAfterLogin,
        getRefreshToken,
        getToken,
        getUserEmail,
        getUserId,
        getUserRole,
        getFullName,
        getPhone,
        login,
        logout,
        redirectToLogin,
        requireLogin,
        signup,
        saveSession,
        syncUserProfile
    };
})();
