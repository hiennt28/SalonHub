import {
  formatCurrency,
  formatDateTime
} from "../../lib/formatters";
import { EmptyState, Panel, StatCard } from "../ui/Panel";

export function OwnerStudioView({ owner, discover, actions, busyAction }) {
  const {
    ownerSalon,
    ownerBookings,
    ownerNotifications,
    ownerReport,
    salonForm,
    categoryForm,
    serviceForm
  } = owner;

  const { categories } = discover;

  return (
    <div className="studio-grid">
      <Panel
        kicker="Owner overview"
        title="Salon studio"
        subtitle="Tong quan booking-service va notification-service cho tai khoan chu salon."
        tone="accent"
      >
        {ownerReport ? (
          <div className="stats-grid">
            <StatCard
              label="Doanh thu"
              value={formatCurrency(ownerReport.totalEarnings)}
              hint={ownerReport.salonName || "Salon hien tai"}
            />
            <StatCard
              label="Tong booking"
              value={ownerReport.totalBookings || 0}
              hint="Tat ca lich hen"
            />
            <StatCard
              label="Da huy"
              value={ownerReport.totalCancelledBookings || 0}
              hint="Cancelled"
            />
            <StatCard
              label="Hoan tien"
              value={formatCurrency(ownerReport.totalRefund)}
              hint="Tong refund"
            />
          </div>
        ) : (
          <EmptyState
            title="Chua co bao cao"
            description="Can co salon va booking de hien thi report tai day."
          />
        )}
      </Panel>

      <Panel
        kicker="Salon setup"
        title={ownerSalon ? "Cap nhat salon" : "Tao salon moi"}
        subtitle="Map theo `POST /api/salons` va `PATCH /api/salons/{salonId}`."
      >
        <form className="stack-form" onSubmit={actions.handleSaveSalon}>
          <div className="form-row">
            <label>
              Ten salon
              <input
                value={salonForm.name}
                onChange={(event) =>
                  actions.setSalonForm({ ...salonForm, name: event.target.value })
                }
                required
              />
            </label>
            <label>
              City
              <input
                value={salonForm.city}
                onChange={(event) =>
                  actions.setSalonForm({ ...salonForm, city: event.target.value })
                }
                required
              />
            </label>
          </div>

          <label>
            Dia chi
            <input
              value={salonForm.address}
              onChange={(event) =>
                actions.setSalonForm({ ...salonForm, address: event.target.value })
              }
              required
            />
          </label>

          <div className="form-row">
            <label>
              So dien thoai
              <input
                value={salonForm.phoneNumber}
                onChange={(event) =>
                  actions.setSalonForm({
                    ...salonForm,
                    phoneNumber: event.target.value
                  })
                }
              />
            </label>
            <label>
              Email
              <input
                type="email"
                value={salonForm.email}
                onChange={(event) =>
                  actions.setSalonForm({ ...salonForm, email: event.target.value })
                }
              />
            </label>
          </div>

          <label>
            Image URLs
            <input
              value={salonForm.images}
              onChange={(event) =>
                actions.setSalonForm({ ...salonForm, images: event.target.value })
              }
              placeholder="url1, url2, url3"
            />
          </label>

          <div className="form-row">
            <label>
              Open time
              <input
                type="time"
                value={salonForm.openTime}
                onChange={(event) =>
                  actions.setSalonForm({ ...salonForm, openTime: event.target.value })
                }
                required
              />
            </label>
            <label>
              Close time
              <input
                type="time"
                value={salonForm.closeTime}
                onChange={(event) =>
                  actions.setSalonForm({ ...salonForm, closeTime: event.target.value })
                }
                required
              />
            </label>
          </div>

          <button className="button button-primary" disabled={busyAction === "save-salon"}>
            {busyAction === "save-salon"
              ? "Dang luu..."
              : ownerSalon
                ? "Cap nhat salon"
                : "Tao salon"}
          </button>
        </form>
      </Panel>

      <Panel
        kicker="Category manager"
        title="Quan ly categories"
        subtitle="Map theo category-service owner endpoints."
      >
        <form className="stack-form" onSubmit={actions.handleCreateCategory}>
          <label>
            Ten category
            <input
              value={categoryForm.name}
              onChange={(event) =>
                actions.setCategoryForm({
                  ...categoryForm,
                  name: event.target.value
                })
              }
              required
            />
          </label>
          <label>
            Image URL
            <input
              value={categoryForm.image}
              onChange={(event) =>
                actions.setCategoryForm({
                  ...categoryForm,
                  image: event.target.value
                })
              }
            />
          </label>
          <button
            className="button button-primary"
            disabled={busyAction === "create-category" || !ownerSalon}
          >
            {busyAction === "create-category" ? "Dang them..." : "Them category"}
          </button>
        </form>

        <div className="chip-wrap">
          {categories.length ? (
            categories.map((category) => (
              <div key={category.id} className="chip-card">
                <span>{category.name}</span>
                <button
                  className="button-link"
                  onClick={() => actions.handleDeleteCategory(category.id)}
                  disabled={busyAction === `delete-category-${category.id}`}
                >
                  Xoa
                </button>
              </div>
            ))
          ) : (
            <p className="muted-copy">Chua co category nao cho salon nay.</p>
          )}
        </div>
      </Panel>

      <Panel
        kicker="Service manager"
        title="Them service offering"
        subtitle="Map theo service-offering-service owner endpoints."
      >
        <form className="stack-form" onSubmit={actions.handleCreateService}>
          <label>
            Ten service
            <input
              value={serviceForm.name}
              onChange={(event) =>
                actions.setServiceForm({ ...serviceForm, name: event.target.value })
              }
              required
            />
          </label>

          <label>
            Mo ta
            <textarea
              rows="4"
              value={serviceForm.description}
              onChange={(event) =>
                actions.setServiceForm({
                  ...serviceForm,
                  description: event.target.value
                })
              }
              required
            />
          </label>

          <div className="form-row">
            <label>
              Price
              <input
                type="number"
                min="0"
                value={serviceForm.price}
                onChange={(event) =>
                  actions.setServiceForm({
                    ...serviceForm,
                    price: event.target.value
                  })
                }
                required
              />
            </label>
            <label>
              Duration
              <input
                type="number"
                min="1"
                value={serviceForm.duration}
                onChange={(event) =>
                  actions.setServiceForm({
                    ...serviceForm,
                    duration: event.target.value
                  })
                }
                required
              />
            </label>
          </div>

          <div className="form-row">
            <label>
              Category
              <select
                value={serviceForm.categoryId}
                onChange={(event) =>
                  actions.setServiceForm({
                    ...serviceForm,
                    categoryId: event.target.value
                  })
                }
                required
              >
                <option value="">Chon category</option>
                {categories.map((category) => (
                  <option key={category.id} value={category.id}>
                    {category.name}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Image URL
              <input
                value={serviceForm.image}
                onChange={(event) =>
                  actions.setServiceForm({
                    ...serviceForm,
                    image: event.target.value
                  })
                }
              />
            </label>
          </div>

          <button
            className="button button-primary"
            disabled={busyAction === "create-service" || !ownerSalon}
          >
            {busyAction === "create-service" ? "Dang them..." : "Them service"}
          </button>
        </form>
      </Panel>

      <Panel
        kicker="Salon bookings"
        title="Lich hen cua salon"
        subtitle="Cho phep xac nhan hoac huy booking."
      >
        {ownerBookings.length ? (
          <div className="stack-list">
            {ownerBookings.map((booking) => (
              <article key={booking.id} className="booking-row">
                <div>
                  <h3>Booking #{booking.id}</h3>
                  <p>
                    {formatDateTime(booking.startTime)} -{" "}
                    {formatDateTime(booking.endTime)}
                  </p>
                </div>
                <div className="booking-side">
                  <strong>{formatCurrency(booking.totalPrice)}</strong>
                  <span className="status-chip">{booking.status}</span>
                </div>
                <div className="toolbar-inline">
                  <button
                    className="button button-secondary"
                    onClick={() => actions.handleOwnerBookingStatus(booking.id, "CONFIRMED")}
                  >
                    Confirm
                  </button>
                  <button
                    className="button button-secondary danger"
                    onClick={() => actions.handleOwnerBookingStatus(booking.id, "CANCELLED")}
                  >
                    Cancel
                  </button>
                </div>
              </article>
            ))}
          </div>
        ) : (
          <EmptyState
            title="Chua co booking nao"
            description="Booking cua salon owner se hien thi tai day khi co don dat lich."
          />
        )}
      </Panel>

      <Panel
        kicker="Owner notifications"
        title="Thong bao theo salon"
        subtitle="Du lieu notification-service theo salon hien tai."
      >
        {ownerNotifications.length ? (
          <div className="notification-list">
            {ownerNotifications.map((notification) => (
              <article key={notification.id} className="notification-row notification-read">
                <div>
                  <span className="notification-type">{notification.type}</span>
                  <h3>{notification.description}</h3>
                  <p>
                    Booking #{notification.bookingId} |{" "}
                    {formatDateTime(notification.createdAt)}
                  </p>
                </div>
              </article>
            ))}
          </div>
        ) : (
          <EmptyState
            title="Thong bao salon dang trong"
            description="Khi backend phat sinh su kien lien quan den salon, thong bao se hien thi tai day."
          />
        )}
      </Panel>
    </div>
  );
}
