import { AuthPanel } from "./components/auth/AuthPanel";
import { BookingsView } from "./components/customer/BookingsView";
import { NotificationsView } from "./components/customer/NotificationsView";
import { DiscoverView } from "./components/discover/DiscoverView";
import { OwnerStudioView } from "./components/owner/OwnerStudioView";
import { Banner } from "./components/ui/Panel";
import { useSalonPlatform } from "./hooks/useSalonPlatform";

function tabsForRole(showOwnerStudio) {
  const items = [
    { id: "discover", label: "Discover" },
    { id: "bookings", label: "My bookings" },
    { id: "notifications", label: "Notifications" }
  ];

  if (showOwnerStudio) {
    items.push({ id: "studio", label: "Salon studio" });
  }

  return items;
}

export default function App() {
  const { session, discover, customer, owner, navigation, actions } =
    useSalonPlatform();

  const tabs = tabsForRole(session.showOwnerStudio);

  return (
    <div className="app-frame">
      <div className="page-glow page-glow-left" />
      <div className="page-glow page-glow-right" />

      <header className="hero-shell">
        <div className="hero-copy">
          <p className="hero-kicker">SOA salon platform</p>
          <h1>Frontend moi, tach file ro rang va khop API microservices.</h1>
          <p className="hero-description">
            Giao dien duoc lam lai theo huong dashboard sach hon, de doc hon va
            map truc tiep vao cac service trong thu muc `services`: user, salon,
            category, service offering, booking, payment va notification.
          </p>
          <div className="hero-badges">
            <span>Auth</span>
            <span>Salon browsing</span>
            <span>Booking + payment</span>
            <span>Owner management</span>
          </div>
        </div>

        <AuthPanel session={session} actions={actions} />
      </header>

      <Banner tone="success" message={session.statusMessage} />
      <Banner tone="error" message={session.errorMessage} />

      {session.isAuthenticated ? (
        <>
          <nav className="tab-bar">
            {tabs.map((tab) => (
              <button
                key={tab.id}
                className={navigation.activeTab === tab.id ? "active" : ""}
                onClick={() => actions.setActiveTab(tab.id)}
                type="button"
              >
                {tab.label}
              </button>
            ))}
          </nav>

          {navigation.activeTab === "discover" ? (
            <DiscoverView
              discover={discover}
              actions={actions}
              busyAction={session.busyAction}
            />
          ) : null}

          {navigation.activeTab === "bookings" ? (
            <BookingsView bookings={customer.bookings} />
          ) : null}

          {navigation.activeTab === "notifications" ? (
            <NotificationsView
              title="Thong bao cua ban"
              subtitle="Lay du lieu tu notification-service theo user id."
              notifications={customer.notifications}
              onMarkRead={actions.handleMarkNotificationRead}
              busyAction={session.busyAction}
            />
          ) : null}

          {navigation.activeTab === "studio" && session.showOwnerStudio ? (
            <OwnerStudioView
              owner={owner}
              discover={discover}
              actions={actions}
              busyAction={session.busyAction}
            />
          ) : null}
        </>
      ) : null}
    </div>
  );
}
