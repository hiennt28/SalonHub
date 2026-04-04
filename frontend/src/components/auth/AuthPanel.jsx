import { getRoleLabel } from "../../lib/formatters";
import { Panel } from "../ui/Panel";

export function AuthPanel({ session, actions }) {
  const {
    authMode,
    isAuthenticated,
    profile,
    role,
    loginForm,
    signupForm,
    busyAction
  } = session;

  if (isAuthenticated) {
    return (
      <Panel
        kicker="Current session"
        title={profile?.fullName || profile?.email || "Tai khoan cua ban"}
        subtitle="Trang thai dang nhap va thong tin co ban"
        tone="soft"
        actions={
          <button className="button button-secondary" onClick={actions.handleLogout}>
            Dang xuat
          </button>
        }
      >
        <div className="profile-grid">
          <div className="profile-card">
            <span className="muted-label">Vai tro</span>
            <strong>{getRoleLabel(role)}</strong>
          </div>
          <div className="profile-card">
            <span className="muted-label">Email</span>
            <strong>{profile?.email || "-"}</strong>
          </div>
          <div className="profile-card">
            <span className="muted-label">So dien thoai</span>
            <strong>{profile?.phone || "Chua cap nhat"}</strong>
          </div>
        </div>
      </Panel>
    );
  }

  return (
    <Panel
      kicker="Bat dau"
      title={authMode === "login" ? "Dang nhap" : "Dang ky tai khoan"}
      subtitle="Frontend nay map truc tiep vao cac endpoint auth va user-service."
      tone="soft"
      actions={
        <div className="segment-control">
          <button
            className={authMode === "login" ? "active" : ""}
            type="button"
            onClick={() => actions.setAuthMode("login")}
          >
            Login
          </button>
          <button
            className={authMode === "signup" ? "active" : ""}
            type="button"
            onClick={() => actions.setAuthMode("signup")}
          >
            Sign up
          </button>
        </div>
      }
    >
      {authMode === "login" ? (
        <form className="stack-form" onSubmit={actions.handleLogin}>
          <label>
            Email
            <input
              type="email"
              value={loginForm.email}
              onChange={(event) =>
                actions.setLoginForm({ ...loginForm, email: event.target.value })
              }
              placeholder="email@example.com"
              required
            />
          </label>
          <label>
            Password
            <input
              type="password"
              value={loginForm.password}
              onChange={(event) =>
                actions.setLoginForm({ ...loginForm, password: event.target.value })
              }
              placeholder="Nhap mat khau"
              required
            />
          </label>
          <button className="button button-primary" disabled={busyAction === "login"}>
            {busyAction === "login" ? "Dang dang nhap..." : "Dang nhap"}
          </button>
        </form>
      ) : (
        <form className="stack-form" onSubmit={actions.handleSignup}>
          <div className="form-row">
            <label>
              First name
              <input
                value={signupForm.firstName}
                onChange={(event) =>
                  actions.setSignupForm({
                    ...signupForm,
                    firstName: event.target.value
                  })
                }
                required
              />
            </label>
            <label>
              Last name
              <input
                value={signupForm.lastName}
                onChange={(event) =>
                  actions.setSignupForm({
                    ...signupForm,
                    lastName: event.target.value
                  })
                }
                required
              />
            </label>
          </div>
          <label>
            Email
            <input
              type="email"
              value={signupForm.email}
              onChange={(event) =>
                actions.setSignupForm({ ...signupForm, email: event.target.value })
              }
              required
            />
          </label>
          <label>
            Password
            <input
              type="password"
              value={signupForm.password}
              onChange={(event) =>
                actions.setSignupForm({ ...signupForm, password: event.target.value })
              }
              required
            />
          </label>
          <label>
            Vai tro
            <select
              value={signupForm.role}
              onChange={(event) =>
                actions.setSignupForm({ ...signupForm, role: event.target.value })
              }
            >
              <option value="CUSTOMER">CUSTOMER</option>
              <option value="SALON_OWNER">SALON_OWNER</option>
            </select>
          </label>
          <button className="button button-primary" disabled={busyAction === "signup"}>
            {busyAction === "signup" ? "Dang tao tai khoan..." : "Tao tai khoan"}
          </button>
        </form>
      )}
    </Panel>
  );
}
