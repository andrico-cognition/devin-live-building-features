import { useState } from 'react';
import { money } from '../format.js';

export default function OrderForm({ config, products, error, onError, onSubmit }) {
  const [customerEmail, setCustomerEmail] = useState('');
  const [shippingMethod, setShippingMethod] = useState('STANDARD');
  const [quantities, setQuantities] = useState({});
  const [discountCode, setDiscountCode] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    const lines = Object.entries(quantities)
      .map(([sku, quantity]) => ({ sku, quantity: Number(quantity) }))
      .filter((line) => line.quantity > 0);
    if (lines.length === 0) {
      onError('Add at least one item.');
      return;
    }
    setSubmitting(true);
    const order = { customerEmail, shippingMethod, lines };
    if (discountCode.trim() !== '') {
      order.discountCode = discountCode;
    }
    const placed = await onSubmit(order);
    if (placed) {
      setQuantities({});
      setDiscountCode('');
    }
    setSubmitting(false);
  }

  return (
    <form onSubmit={handleSubmit} noValidate>
      <label htmlFor="customer-email">Customer email</label>
      <input
        id="customer-email"
        type="email"
        placeholder="customer@example.com"
        value={customerEmail}
        onChange={(e) => setCustomerEmail(e.target.value)}
      />

      <table>
        <thead>
          <tr>
            <th>Product</th>
            <th className="num">Price</th>
            <th className="num">In stock</th>
            <th className="num">Quantity</th>
          </tr>
        </thead>
        <tbody>
          {products.map((product) => (
            <tr key={product.sku}>
              <td>{product.name}</td>
              <td className="num">{money(product.unitPrice)}</td>
              <td className="num">{product.stock}</td>
              <td className="num">
                <input
                  className="qty"
                  type="number"
                  min="0"
                  aria-label={`Quantity of ${product.name}`}
                  value={quantities[product.sku] ?? 0}
                  onChange={(e) => setQuantities({ ...quantities, [product.sku]: e.target.value })}
                />
              </td>
            </tr>
          ))}
        </tbody>
      </table>

      <label htmlFor="shipping-method">Shipping</label>
      <select id="shipping-method" value={shippingMethod} onChange={(e) => setShippingMethod(e.target.value)}>
        <option value="STANDARD">Standard</option>
        {config?.features.expressShipping && (
          <option value="EXPRESS">Express ({money(config.pricing.expressShipping)})</option>
        )}
      </select>
      {config && (
        <p className="hint">
          Standard shipping is {money(config.pricing.standardShipping)}, free from{' '}
          {money(config.pricing.freeShippingThreshold)}.
        </p>
      )}

      <label htmlFor="discount-code">Discount code</label>
      <input
        id="discount-code"
        type="text"
        placeholder="Optional"
        autoComplete="off"
        value={discountCode}
        onChange={(e) => setDiscountCode(e.target.value)}
      />

      <button type="submit" disabled={submitting}>Place order</button>
      {error && <p className="error" role="alert">{error}</p>}
    </form>
  );
}
