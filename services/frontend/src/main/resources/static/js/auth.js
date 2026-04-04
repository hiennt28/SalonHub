window.SalonHubAuth = (() => {
    const API_GATEWAY = "http://localhost:5000";
    const KNOWN_ROLES = ["ADMIN", "SALON_OWNER", "CUSTOMER"];
    const BROKEN_TEXT_PATTERN = /(?:Ã.|Ä.|áº|á»|Â|Æ|Ð|â)/;

    function repairUtf8Text(value) {
        if (typeof value !== "string") {
            return value ?? "";
        }

        const trimmed = value.trim();
        if (!trimmed || !BROKEN_TEXT_PATTERN.test(trimmed)) {
            return value;
        }

        try {
            const bytes = Uint8Array.from(trimmed, (char) => char.charCodeAt(0) & 0xff);
            const decoded = new TextDecoder("utf-8", { fatal: true }).decode(bytes);
            return decoded || value;
        } catch (_) {
            return value;
        }
    }

    function cleanUser(user) {
        if (!user) {
            return null;
        }

        return {
            ...user,
            email: repairUtf8Text(user.email),
            fullName: repairUtf8Text(user.fullName),
            phone: repairUtf8Text(user.phone)
        };
    }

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
        return repairUtf8Text(localStorage.getItem("userEmail"));
    }

    function getFullName() {
        return repairUtf8Text(localStorage.getItem("fullName"));
    }

    function getPhone() {
        return repairUtf8Text(localStorage.getItem("phone"));
    }

    function decodeBase64Url(value) {
        const normalized = value.replace(/-/g, "+").replace(/_/g, "/");
        const padded = normalized + "=".repeat((4 - normalized.length % 4) % 4);
        return atob(padded);
    }

    function decodeJwtPayload(token) {
        if (!token) {
            return null;
        }

        try {
            const parts = token.split(".");
            if (parts.length < 2) {
                return null;
            }

            return JSON.parse(decodeBase64Url(parts[1]));
        } catch (_) {
            return null;
        }
    }

    function normalizeRole(role) {
        if (!role) {
            return null;
        }

        const normalized = String(role).replace(/^ROLE_/i, "").toUpperCase();
        return KNOWN_ROLES.includes(normalized) ? normalized : null;
    }

    function extractRoleFromClaims(claims) {
        if (!claims) {
            return null;
        }

        const realmRoles = Array.isArray(claims.realm_access?.roles) ? claims.realm_access.roles : [];
        for (const role of realmRoles) {
            const normalized = normalizeRole(role);
            if (normalized) {
                return normalized;
            }
        }

        const resources = claims.resource_access ? Object.values(claims.resource_access) : [];
        for (const resource of resources) {
            const roles = Array.isArray(resource?.roles) ? resource.roles : [];
            for (const role of roles) {
                const normalized = normalizeRole(role);
                if (normalized) {
                    return normalized;
                }
            }
        }

        return null;
    }

    function extractFallbackUserFromToken(token) {
        const claims = decodeJwtPayload(token);
        if (!claims) {
            return {};
        }

        return {
            email: claims.email || claims.preferred_username || null,
            fullName: claims.name || [claims.given_name, claims.family_name].filter(Boolean).join(" ").trim() || null,
            role: extractRoleFromClaims(claims)
        };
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
        const normalizedUser = cleanUser(user);
        const normalizedFallbackUser = cleanUser(fallbackUser);

        localStorage.setItem("token", token);

        if (refreshToken) {
            localStorage.setItem("refresh_token", refreshToken);
        }

        if (normalizedUser?.id != null) {
            localStorage.setItem("userId", normalizedUser.id);
        }

        if (normalizedUser?.role) {
            localStorage.setItem("userRole", normalizedUser.role);
        } else if (role) {
            localStorage.setItem("userRole", role);
        } else if (normalizedFallbackUser?.role) {
            localStorage.setItem("userRole", normalizedFallbackUser.role);
        }

        if (normalizedUser?.email) {
            localStorage.setItem("userEmail", normalizedUser.email);
        } else if (normalizedFallbackUser?.email) {
            localStorage.setItem("userEmail", normalizedFallbackUser.email);
        }

        if (normalizedUser?.fullName) {
            localStorage.setItem("fullName", normalizedUser.fullName);
        } else if (normalizedFallbackUser?.fullName) {
            localStorage.setItem("fullName", normalizedFallbackUser.fullName);
        }

        if (normalizedUser?.phone) {
            localStorage.setItem("phone", normalizedUser.phone);
        } else if (normalizedFallbackUser?.phone) {
            localStorage.setItem("phone", normalizedFallbackUser.phone);
        }
    }

    function getCachedUser() {
        return cleanUser({
            id: getUserId(),
            role: getUserRole(),
            email: getUserEmail(),
            fullName: getFullName(),
            phone: getPhone()
        });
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

        return cleanUser(await response.json());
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
        const tokenFallbackUser = extractFallbackUserFromToken(token);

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
            fallbackUser: {
                ...tokenFallbackUser,
                ...fallbackUser,
                role: fallbackUser?.role || payload.data.role || tokenFallbackUser.role
            }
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
        syncUserProfile,
        repairUtf8Text
    };
})();
