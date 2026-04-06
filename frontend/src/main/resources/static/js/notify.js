window.SalonHubNotify = (() => {
    function ensureRoot() {
        let root = document.getElementById("sh-notify-root");
        if (root) {
            return root;
        }

        root = document.createElement("div");
        root.id = "sh-notify-root";
        root.style.position = "fixed";
        root.style.inset = "0";
        root.style.display = "flex";
        root.style.alignItems = "center";
        root.style.justifyContent = "center";
        root.style.pointerEvents = "none";
        root.style.zIndex = "9999";
        document.body.appendChild(root);
        return root;
    }

    function show(message, type = "success", duration = 2200) {
        const root = ensureRoot();
        const toast = document.createElement("div");
        const isSuccess = type === "success";

        toast.textContent = message;
        toast.style.minWidth = "280px";
        toast.style.maxWidth = "420px";
        toast.style.margin = "16px";
        toast.style.padding = "16px 22px";
        toast.style.borderRadius = "18px";
        toast.style.textAlign = "center";
        toast.style.fontWeight = "700";
        toast.style.fontSize = "16px";
        toast.style.color = isSuccess ? "#14532d" : "#991b1b";
        toast.style.background = isSuccess ? "rgba(220, 252, 231, 0.96)" : "rgba(254, 226, 226, 0.97)";
        toast.style.border = isSuccess ? "1px solid #86efac" : "1px solid #fca5a5";
        toast.style.boxShadow = "0 18px 45px rgba(0,0,0,0.14)";
        toast.style.backdropFilter = "blur(8px)";
        toast.style.opacity = "0";
        toast.style.transform = "translateY(8px) scale(0.98)";
        toast.style.transition = "opacity 0.22s ease, transform 0.22s ease";

        root.appendChild(toast);

        requestAnimationFrame(() => {
            toast.style.opacity = "1";
            toast.style.transform = "translateY(0) scale(1)";
        });

        window.setTimeout(() => {
            toast.style.opacity = "0";
            toast.style.transform = "translateY(-8px) scale(0.98)";
            window.setTimeout(() => toast.remove(), 220);
        }, duration);
    }

    return {
        show
    };
})();
