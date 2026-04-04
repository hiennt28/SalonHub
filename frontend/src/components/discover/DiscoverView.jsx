import {
  formatCurrency,
  formatDateTime,
  formatTime
} from "../../lib/formatters";
import { EmptyState, Panel, StatCard } from "../ui/Panel";

export function DiscoverView({ discover, actions, busyAction }) {
  const {
    cityFilter,
    salons,
    selectedSalon,
    selectedCategoryId,
    categories,
    serviceOfferings,
    selectedServiceIds,
    bookingForm,
    bookingSlots,
    totalBookingMinutes,
    totalBookingPrice,
    computedEndTime,
    bookingConflict
  } = discover;

  return (
    <div className="workspace-grid">
      <Panel
        kicker="Salon directory"
        title="Danh sach salon"
        subtitle="Lay du lieu tu salon-service va cho phep loc theo thanh pho."
        actions={
          <div className="toolbar-inline">
            <input
              className="compact-input"
              placeholder="Nhap city"
              value={cityFilter}
              onChange={(event) => actions.setCityFilter(event.target.value)}
            />
            <button className="button button-secondary" onClick={actions.handleRefreshSalons}>
              Tim
            </button>
          </div>
        }
      >
        <div className="salon-list">
          {salons.length ? (
            salons.map((salon) => (
              <button
                key={salon.id}
                className={`salon-tile ${selectedSalon?.id === salon.id ? "active" : ""}`}
                onClick={() => actions.handleSelectSalon(salon)}
                type="button"
              >
                <div>
                  <h3>{salon.name}</h3>
                  <p>{salon.address || "Chua cap nhat dia chi"}</p>
                </div>
                <div className="salon-meta">
                  <span>{salon.city}</span>
                  <strong>
                    {formatTime(salon.openTime)} - {formatTime(salon.closeTime)}
                  </strong>
                </div>
              </button>
            ))
          ) : (
            <EmptyState
              title="Chua co salon"
              description="Khi salon-service co du lieu, danh sach se hien thi tai day."
            />
          )}
        </div>
      </Panel>

      <Panel
        kicker="Salon details"
        title={selectedSalon?.name || "Chon mot salon"}
        subtitle="Category-service va service-offering-service duoc nhom theo salon dang chon."
        actions={
          selectedSalon ? (
            <select
              value={selectedCategoryId}
              onChange={(event) => actions.setSelectedCategoryId(event.target.value)}
            >
              <option value="">Tat ca categories</option>
              {categories.map((category) => (
                <option key={category.id} value={category.id}>
                  {category.name}
                </option>
              ))}
            </select>
          ) : null
        }
      >
        {selectedSalon ? (
          <div className="spotlight-stack">
            <div className="spotlight-card">
              <div>
                <span className="muted-label">Lien he</span>
                <strong>{selectedSalon.phoneNumber || selectedSalon.email || "-"}</strong>
              </div>
              <div>
                <span className="muted-label">Dia chi</span>
                <strong>{selectedSalon.address || "Dang cap nhat"}</strong>
              </div>
              <div>
                <span className="muted-label">Categories</span>
                <strong>{categories.length}</strong>
              </div>
            </div>

            <div className="service-grid">
              {serviceOfferings.length ? (
                serviceOfferings.map((service) => {
                  const selected = selectedServiceIds.includes(service.id);

                  return (
                    <button
                      key={service.id}
                      className={`service-tile ${selected ? "selected" : ""}`}
                      onClick={() => actions.handleToggleService(service.id)}
                      type="button"
                    >
                      <span className="service-name">{service.name}</span>
                      <strong>{formatCurrency(service.price)}</strong>
                      <small>{service.duration} phut</small>
                      <p>{service.description}</p>
                    </button>
                  );
                })
              ) : (
                <EmptyState
                  title="Salon nay chua co service"
                  description="Khi service-offering-service co du lieu, danh sach se duoc cap nhat."
                />
              )}
            </div>
          </div>
        ) : (
          <EmptyState
            title="Chua chon salon"
            description="Chon mot salon o cot ben trai de xem thong tin va dat lich."
          />
        )}
      </Panel>

      <Panel
        kicker="Booking planner"
        title="Dat lich nhanh"
        subtitle="Frontend tao booking qua booking-service va mo payment link neu backend tra ve."
      >
        {selectedSalon ? (
          <form className="stack-form" onSubmit={actions.handleCreateBooking}>
            <div className="form-row">
              <label>
                Ngay hen
                <input
                  type="date"
                  value={bookingForm.date}
                  onChange={(event) =>
                    actions.setBookingForm({
                      ...bookingForm,
                      date: event.target.value
                    })
                  }
                  required
                />
              </label>
              <label>
                Gio bat dau
                <input
                  type="time"
                  value={bookingForm.startTime}
                  onChange={(event) =>
                    actions.setBookingForm({
                      ...bookingForm,
                      startTime: event.target.value
                    })
                  }
                  required
                />
              </label>
            </div>

            <div className="stats-grid">
              <StatCard
                label="So service"
                value={selectedServiceIds.length}
                hint="Da chon"
              />
              <StatCard
                label="Tong thoi luong"
                value={`${totalBookingMinutes} phut`}
                hint="Tinh tu duration"
              />
              <StatCard
                label="Tong gia"
                value={formatCurrency(totalBookingPrice)}
                hint="Payment method STRIPE"
              />
            </div>

            <div className="note-box">
              <p>
                <strong>Ket thuc du kien:</strong>{" "}
                {computedEndTime ? formatDateTime(computedEndTime) : "-"}
              </p>
              <p>
                <strong>Trang thai slot:</strong>{" "}
                {bookingConflict ? "Dang bi trung lich" : "Kha dung"}
              </p>
            </div>

            <div className="slot-cloud">
              {bookingSlots.length ? (
                bookingSlots.map((slot, index) => (
                  <span
                    key={`${slot.startTime}-${index}`}
                    className="slot-pill"
                  >
                    {formatDateTime(slot.startTime)} - {formatDateTime(slot.endTime)}
                  </span>
                ))
              ) : (
                <p className="muted-copy">
                  Cac slot da dat trong ngay nay se duoc hien thi tai day.
                </p>
              )}
            </div>

            <button
              className="button button-primary"
              disabled={busyAction === "create-booking" || bookingConflict}
            >
              {busyAction === "create-booking" ? "Dang tao booking..." : "Tao booking"}
            </button>
          </form>
        ) : (
          <EmptyState
            title="Booking planner dang doi"
            description="Can chon salon va it nhat mot service truoc khi dat lich."
          />
        )}
      </Panel>
    </div>
  );
}
