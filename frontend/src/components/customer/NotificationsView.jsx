import { formatDateTime } from "../../lib/formatters";
import { EmptyState, Panel } from "../ui/Panel";

export function NotificationsView({
  title,
  subtitle,
  notifications,
  onMarkRead,
  busyAction,
  allowReadAction = true
}) {
  return (
    <div className="single-column">
      <Panel kicker="Notification center" title={title} subtitle={subtitle}>
        {notifications.length ? (
          <div className="notification-list">
            {notifications.map((notification) => (
              <article
                key={notification.id}
                className={`notification-row ${
                  notification.wasRead ? "notification-read" : "notification-unread"
                }`}
              >
                <div>
                  <span className="notification-type">{notification.type}</span>
                  <h3>{notification.description}</h3>
                  <p>
                    Booking #{notification.bookingId} |{" "}
                    {formatDateTime(notification.createdAt)}
                  </p>
                </div>
                {allowReadAction && !notification.wasRead ? (
                  <button
                    className="button button-secondary"
                    onClick={() => onMarkRead(notification.id)}
                    disabled={busyAction === `read-${notification.id}`}
                  >
                    Danh dau da doc
                  </button>
                ) : (
                  <span className="status-chip">
                    {notification.wasRead ? "Da doc" : "Thong bao"}
                  </span>
                )}
              </article>
            ))}
          </div>
        ) : (
          <EmptyState
            title="Chua co thong bao"
            description="Notification-service se day du lieu vao day khi backend co su kien."
          />
        )}
      </Panel>
    </div>
  );
}
