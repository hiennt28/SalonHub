import { formatCurrency, formatDateTime } from "../../lib/formatters";
import { EmptyState, Panel } from "../ui/Panel";

export function BookingsView({ bookings }) {
  return (
    <div className="single-column">
      <Panel
        kicker="Customer bookings"
        title="Lich hen cua ban"
        subtitle="Du lieu duoc lay tu booking-service theo token nguoi dung hien tai."
      >
        {bookings.length ? (
          <div className="table-shell">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Salon</th>
                  <th>Bat dau</th>
                  <th>Ket thuc</th>
                  <th>Status</th>
                  <th>Tong tien</th>
                </tr>
              </thead>
              <tbody>
                {bookings.map((booking) => (
                  <tr key={booking.id}>
                    <td>{booking.id}</td>
                    <td>{booking.salonId}</td>
                    <td>{formatDateTime(booking.startTime)}</td>
                    <td>{formatDateTime(booking.endTime)}</td>
                    <td>{booking.status}</td>
                    <td>{formatCurrency(booking.totalPrice)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <EmptyState
            title="Chua co booking nao"
            description="Sau khi tao booking o tab Discover, lich hen se hien thi tai day."
          />
        )}
      </Panel>
    </div>
  );
}
