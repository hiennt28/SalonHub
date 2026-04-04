window.SalonHubAuth = (() => {
    const API_GATEWAY = "http://localhost:5000";
    const KNOWN_ROLES = ["ADMIN", "SALON_OWNER", "CUSTOMER"];
    const KEYCLOAK_BASE_URL = "http://localhost:8080";
    const KEYCLOAK_REALM = "master";
    const KEYCLOAK_CLIENT_ID = "salon-booking-client";
    const KEYCLOAK_REDIRECT_URI = `${window.location.origin}/index.html`;
    const KEYCLOAK_AUTH_URL = `${KEYCLOAK_BASE_URL}/realms/${KEYCLOAK_REALM}/protocol/openid-connect/auth`;
    const KEYCLOAK_TOKEN_URL = `${KEYCLOAK_BASE_URL}/realms/${KEYCLOAK_REALM}/protocol/openid-connect/token`;
    const KEYCLOAK_ISSUER = `${KEYCLOAK_BASE_URL}/realms/${KEYCLOAK_REALM}`;
    const GOOGLE_LOGIN_REDIRECT_KEY = "google_login_redirect";
    const GOOGLE_PKCE_VERIFIER_KEY = "google_pkce_verifier";
    const PENDING_ROLE_SETUP_KEY = "pending_role_setup";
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
        localStorage.removeItem(GOOGLE_LOGIN_REDIRECT_KEY);
        localStorage.removeItem(GOOGLE_PKCE_VERIFIER_KEY);
        localStorage.removeItem(PENDING_ROLE_SETUP_KEY);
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
        } else {
            localStorage.removeItem("userId");
        }

        if (normalizedUser?.role) {
            localStorage.setItem("userRole", normalizedUser.role);
        } else if (role) {
            localStorage.setItem("userRole", role);
        } else if (normalizedFallbackUser?.role) {
            localStorage.setItem("userRole", normalizedFallbackUser.role);
        } else {
            localStorage.removeItem("userRole");
        }

        if (normalizedUser?.email) {
            localStorage.setItem("userEmail", normalizedUser.email);
        } else if (normalizedFallbackUser?.email) {
            localStorage.setItem("userEmail", normalizedFallbackUser.email);
        } else {
            localStorage.removeItem("userEmail");
        }

        if (normalizedUser?.fullName) {
            localStorage.setItem("fullName", normalizedUser.fullName);
        } else if (normalizedFallbackUser?.fullName) {
            localStorage.setItem("fullName", normalizedFallbackUser.fullName);
        } else {
            localStorage.removeItem("fullName");
        }

        if (normalizedUser?.phone) {
            localStorage.setItem("phone", normalizedUser.phone);
        } else if (normalizedFallbackUser?.phone) {
            localStorage.setItem("phone", normalizedFallbackUser.phone);
        } else {
            localStorage.removeItem("phone");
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

    function setStoredRedirect(redirectUrl) {
        const safeRedirect = sanitizeRedirect(redirectUrl) || "/index.html";
        localStorage.setItem(GOOGLE_LOGIN_REDIRECT_KEY, safeRedirect);
        return safeRedirect;
    }

    function consumeStoredRedirect(defaultRedirect = "/index.html") {
        const redirect = sanitizeRedirect(localStorage.getItem(GOOGLE_LOGIN_REDIRECT_KEY));
        localStorage.removeItem(GOOGLE_LOGIN_REDIRECT_KEY);
        return redirect || defaultRedirect;
    }

    function getStoredRedirect(defaultRedirect = "/index.html") {
        const redirect = sanitizeRedirect(localStorage.getItem(GOOGLE_LOGIN_REDIRECT_KEY));
        return redirect || defaultRedirect;
    }

    function savePendingRoleSetup(data) {
        localStorage.setItem(PENDING_ROLE_SETUP_KEY, JSON.stringify(cleanUser(data)));
    }

    function getPendingRoleSetup() {
        try {
            const raw = localStorage.getItem(PENDING_ROLE_SETUP_KEY);
            return raw ? cleanUser(JSON.parse(raw)) : null;
        } catch (_) {
            return null;
        }
    }

    function clearPendingRoleSetup() {
        localStorage.removeItem(PENDING_ROLE_SETUP_KEY);
    }

    function isMissingUserProfileError(error) {
        if (!error) {
            return false;
        }

        if (error.status === 404) {
            return true;
        }

        const errorCode = String(error.payload?.errorCode || "").toUpperCase();
        if (errorCode === "USER_NOT_FOUND" || errorCode === "INTERNAL_ERROR") {
            return true;
        }

        const message = String(error.message || "").toLowerCase();
        return message.includes("khong tim thay user")
            || message.includes("không tìm thấy user")
            || message.includes("khong lay duoc thong tin")
            || message.includes("không lấy được thông tin")
            || message.includes("da xay ra loi khong mong muon")
            || message.includes("đã xảy ra lỗi không mong muốn")
            || message.includes("not found");
    }

    function cleanCallbackParams() {
        const url = new URL(window.location.href);
        url.searchParams.delete("code");
        url.searchParams.delete("session_state");
        url.searchParams.delete("iss");
        url.searchParams.delete("state");
        url.searchParams.delete("error");
        url.searchParams.delete("error_description");
        window.history.replaceState({}, document.title, `${url.pathname}${url.search}${url.hash}`);
    }

    function generateRandomString(length = 64) {
        const chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~";
        const bytes = new Uint8Array(length);
        crypto.getRandomValues(bytes);
        return Array.from(bytes, (byte) => chars[byte % chars.length]).join("");
    }

    function base64UrlEncode(buffer) {
        const bytes = new Uint8Array(buffer);
        let binary = "";

        bytes.forEach((byte) => {
            binary += String.fromCharCode(byte);
        });

        return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
    }

    async function createPkceChallenge(verifier) {
        const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(verifier));
        return base64UrlEncode(digest);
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
            let payload = null;

            try {
                payload = await response.json();
                message = payload?.message || payload?.error || payload?.data?.message || message;
            } catch (_) {
                // Keep default message when backend returns no JSON body.
            }

            const error = new Error(message);
            error.status = response.status;
            error.payload = payload;
            throw error;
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

    async function createUserProfile(userData) {
        const token = getToken();
        if (!token) {
            throw new Error("Phiên đăng nhập Google không còn hợp lệ.");
        }

        const payload = {
            fullName: repairUtf8Text(userData.fullName) || repairUtf8Text(userData.email?.split("@")[0]) || "SalonHub User",
            phone: repairUtf8Text(userData.phone) || null,
            role: userData.role
        };

        const response = await fetch(`${API_GATEWAY}/auth/social/complete`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                Authorization: `Bearer ${token}`
            },
            body: JSON.stringify(payload)
        });

        let responsePayload = null;
        try {
            responsePayload = await response.json();
        } catch (_) {
            responsePayload = null;
        }

        if (!response.ok) {
            const message = responsePayload?.message || responsePayload?.error || "Khong tao duoc ho so nguoi dung.";
            const error = new Error(message);
            error.status = response.status;
            error.payload = responsePayload;
            throw error;
        }

        return cleanUser(responsePayload?.data || responsePayload);
    }

    async function refreshAccessToken(refreshToken = getRefreshToken()) {
        if (!refreshToken) {
            throw new Error("Khong tim thay refresh token de cap nhat quyen.");
        }

        const response = await fetch(`${API_GATEWAY}/auth/access-token/refresh-token/${encodeURIComponent(refreshToken)}`);

        let payload = null;
        try {
            payload = await response.json();
        } catch (_) {
            payload = null;
        }

        if (!response.ok || !payload?.data?.jwt) {
            const message = payload?.message || payload?.data?.message || "Khong lam moi duoc phien dang nhap.";
            throw new Error(message);
        }

        return payload.data;
    }

    async function completePendingRoleSetup(role) {
        const pending = getPendingRoleSetup();
        if (!pending?.email) {
            throw new Error("Khong tim thay thong tin dang ky Google dang cho xu ly.");
        }

        const createdUser = await createUserProfile({
            ...pending,
            role
        });

        const refreshedAuth = await refreshAccessToken();

        saveSession({
            token: refreshedAuth.jwt,
            refreshToken: refreshedAuth.refresh_token || getRefreshToken(),
            user: createdUser,
            role
        });

        clearPendingRoleSetup();
        return {
            user: createdUser,
            redirectUrl: consumeStoredRedirect("/index.html")
        };
    }

    async function beginGoogleLogin(redirectUrl = "/index.html") {
        clearSession();
        setStoredRedirect(redirectUrl);

        const verifier = generateRandomString(96);
        const challenge = await createPkceChallenge(verifier);
        localStorage.setItem(GOOGLE_PKCE_VERIFIER_KEY, verifier);

        const authUrl = new URL(KEYCLOAK_AUTH_URL);
        authUrl.searchParams.set("client_id", KEYCLOAK_CLIENT_ID);
        authUrl.searchParams.set("redirect_uri", KEYCLOAK_REDIRECT_URI);
        authUrl.searchParams.set("response_type", "code");
        authUrl.searchParams.set("scope", "openid profile email");
        authUrl.searchParams.set("kc_idp_hint", "google");
        authUrl.searchParams.set("code_challenge", challenge);
        authUrl.searchParams.set("code_challenge_method", "S256");

        window.location.href = authUrl.toString();
    }

    async function exchangeAuthorizationCode(code) {
        const verifier = localStorage.getItem(GOOGLE_PKCE_VERIFIER_KEY);
        const body = new URLSearchParams();
        body.set("grant_type", "authorization_code");
        body.set("client_id", KEYCLOAK_CLIENT_ID);
        body.set("code", code);
        body.set("redirect_uri", KEYCLOAK_REDIRECT_URI);

        if (verifier) {
            body.set("code_verifier", verifier);
        }

        const response = await fetch(KEYCLOAK_TOKEN_URL, {
            method: "POST",
            headers: {
                "Content-Type": "application/x-www-form-urlencoded"
            },
            body: body.toString()
        });

        let payload = null;
        try {
            payload = await response.json();
        } catch (_) {
            payload = null;
        }

        if (!response.ok || !payload?.access_token) {
            const message = payload?.error_description || payload?.error || "Khong doi duoc token tu Keycloak.";
            throw new Error(message);
        }

        return payload;
    }

    async function handleKeycloakCallback() {
        const params = new URLSearchParams(window.location.search);
        const code = params.get("code");
        const issuer = params.get("iss");
        const error = params.get("error");

        if (error) {
            const description = params.get("error_description");
            cleanCallbackParams();
            throw new Error(description || error || "Dang nhap Google that bai.");
        }

        if (!code) {
            return { handled: false };
        }

        if (issuer && issuer !== KEYCLOAK_ISSUER) {
            cleanCallbackParams();
            throw new Error("Issuer tu Keycloak khong khop voi cau hinh frontend.");
        }

        try {
            const tokenPayload = await exchangeAuthorizationCode(code);
            const tokenFallbackUser = extractFallbackUserFromToken(tokenPayload.access_token);

            let profile = null;
            try {
                profile = await fetchUserProfile(tokenPayload.access_token);
            } catch (profileError) {
                if (!isMissingUserProfileError(profileError)) {
                    throw profileError;
                }

                saveSession({
                    token: tokenPayload.access_token,
                    refreshToken: tokenPayload.refresh_token,
                    fallbackUser: tokenFallbackUser
                });

                savePendingRoleSetup({
                    ...tokenFallbackUser,
                    phone: getPhone()
                });

                cleanCallbackParams();

                return {
                    handled: true,
                    requiresRoleSelection: true,
                    redirectUrl: "/select-role.html",
                    user: getCachedUser()
                };
            }

            saveSession({
                token: tokenPayload.access_token,
                refreshToken: tokenPayload.refresh_token,
                user: profile,
                fallbackUser: tokenFallbackUser
            });

            const redirectUrl = consumeStoredRedirect("/index.html");
            clearPendingRoleSetup();
            cleanCallbackParams();

            return {
                handled: true,
                redirectUrl,
                user: profile || getCachedUser()
            };
        } catch (error) {
            cleanCallbackParams();
            throw error;
        } finally {
            localStorage.removeItem(GOOGLE_PKCE_VERIFIER_KEY);
        }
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
        clearPendingRoleSetup();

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
        clearPendingRoleSetup,
        completePendingRoleSetup,
        fetchUserProfile,
        getCachedUser,
        getStoredRedirect,
        getRedirectAfterLogin,
        getRefreshToken,
        getToken,
        getUserEmail,
        getUserId,
        getUserRole,
        getFullName,
        getPhone,
        getPendingRoleSetup,
        beginGoogleLogin,
        handleKeycloakCallback,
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
