import { money } from '../format.js';

export default function OrderConfirmation({ order }) {
  return (
    <section className="panel" aria-label="Order placed">
      <h2>Order placed</h2>
      <dl>
        <dt>Order</dt>
        <dd>#{order.id}</dd>
        <dt>Subtotal</dt>
        <dd>{money(order.subtotal)}</dd>
        {order.discountCode && (
          <>
            <dt>Discount ({order.discountCode})</dt>
            <dd>-{money(order.discount)}</dd>
          </>
        )}
        <dt>Shipping</dt>
        <dd>{Number(order.shipping) === 0 ? 'Free' : money(order.shipping)}</dd>
        <dt>Total</dt>
        <dd className="total">{money(order.total)}</dd>
      </dl>
    </section>
  );
}
