import { money } from '../format.js';

export default function RecentOrders({ orders }) {
  if (orders.length === 0) {
    return <p className="hint">No orders yet.</p>;
  }
  return (
    <table>
      <thead>
        <tr>
          <th>#</th>
          <th>Customer</th>
          <th>Items</th>
          <th>Shipping</th>
          <th className="num">Total</th>
          <th>Status</th>
        </tr>
      </thead>
      <tbody>
        {orders.map((order) => (
          <tr key={order.id}>
            <td>{order.id}</td>
            <td>{order.customerEmail}</td>
            <td>{order.lines.map((line) => `${line.quantity} × ${line.name}`).join(', ')}</td>
            <td>{order.shippingMethod.toLowerCase()}</td>
            <td className="num">{money(order.total)}</td>
            <td>{order.status.toLowerCase()}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
