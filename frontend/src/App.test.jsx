import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import App from './App.jsx';

const config = {
  features: { expressShipping: false },
  pricing: { standardShipping: 4.99, expressShipping: 9.99, freeShippingThreshold: 50.0 },
};
const products = [
  { sku: 'MUG-001', name: 'Stoneware mug', unitPrice: 12.5, stock: 40 },
  { sku: 'KET-001', name: 'Gooseneck kettle', unitPrice: 64.0, stock: 8 },
];
const placedOrder = {
  id: 7,
  customerEmail: 'pat@example.com',
  status: 'PLACED',
  shippingMethod: 'STANDARD',
  lines: [{ sku: 'MUG-001', name: 'Stoneware mug', unitPrice: 12.5, quantity: 2, lineTotal: 25.0 }],
  subtotal: 25.0,
  shipping: 4.99,
  total: 29.99,
};

const json = (status, body) => Promise.resolve({ ok: status < 400, status, json: () => Promise.resolve(body) });

// Fakes the API. `post` decides what POST /api/orders returns.
function stubApi({ configBody = config, post = () => json(201, placedOrder) } = {}) {
  const orders = [];
  const fetchMock = vi.fn((path, options) => {
    if (options?.method === 'POST') {
      return post(JSON.parse(options.body)).then((response) => {
        if (response.ok) orders.unshift(placedOrder);
        return response;
      });
    }
    if (path === '/api/config') return json(200, configBody);
    if (path === '/api/products') return json(200, products);
    return json(200, orders);
  });
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

async function fillOrder(user) {
  await user.type(screen.getByLabelText('Customer email'), 'pat@example.com');
  const quantity = await screen.findByLabelText('Quantity of Stoneware mug');
  await user.clear(quantity);
  await user.type(quantity, '2');
}

describe('Orders Desk page', () => {
  beforeEach(() => vi.unstubAllGlobals());

  it('lists products with price and stock', async () => {
    stubApi();
    render(<App />);
    const row = (await screen.findByText('Gooseneck kettle')).closest('tr');
    expect(within(row).getByText('£64.00')).toBeInTheDocument();
    expect(within(row).getByText('8')).toBeInTheDocument();
    expect(screen.getByText('No orders yet.')).toBeInTheDocument();
  });

  it('places an order and shows the price summary returned by the API', async () => {
    const fetchMock = stubApi();
    const user = userEvent.setup();
    render(<App />);
    await fillOrder(user);
    await user.click(screen.getByRole('button', { name: 'Place order' }));

    const summary = await screen.findByRole('region', { name: 'Order placed' });
    expect(within(summary).getByText('#7')).toBeInTheDocument();
    expect(within(summary).getByText('£25.00')).toBeInTheDocument();
    expect(within(summary).getByText('£4.99')).toBeInTheDocument();
    expect(within(summary).getByText('£29.99')).toBeInTheDocument();

    const post = fetchMock.mock.calls.find(([, options]) => options?.method === 'POST');
    expect(JSON.parse(post[1].body)).toEqual({
      customerEmail: 'pat@example.com',
      shippingMethod: 'STANDARD',
      lines: [{ sku: 'MUG-001', quantity: 2 }],
    });
    expect(await screen.findByText('2 × Stoneware mug')).toBeInTheDocument();
  });

  it('shows shipping as Free when the API returns zero shipping', async () => {
    stubApi({ post: () => json(201, { ...placedOrder, shipping: 0, total: 25.0 }) });
    const user = userEvent.setup();
    render(<App />);
    await fillOrder(user);
    await user.click(screen.getByRole('button', { name: 'Place order' }));
    const summary = await screen.findByRole('region', { name: 'Order placed' });
    expect(within(summary).getByText('Free')).toBeInTheDocument();
  });

  it('shows the API error message when an order is rejected', async () => {
    stubApi({ post: () => json(422, { code: 'OUT_OF_STOCK', message: 'Only 1 of Stoneware mug in stock' }) });
    const user = userEvent.setup();
    render(<App />);
    await fillOrder(user);
    await user.click(screen.getByRole('button', { name: 'Place order' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Only 1 of Stoneware mug in stock');
    expect(screen.queryByRole('region', { name: 'Order placed' })).not.toBeInTheDocument();
  });

  it('asks for at least one item before calling the API', async () => {
    const fetchMock = stubApi();
    const user = userEvent.setup();
    render(<App />);
    await screen.findByText('Stoneware mug');
    await user.click(screen.getByRole('button', { name: 'Place order' }));
    expect(screen.getByRole('alert')).toHaveTextContent('Add at least one item.');
    expect(fetchMock.mock.calls.some(([, options]) => options?.method === 'POST')).toBe(false);
  });

  it('offers express shipping only while its feature flag is on', async () => {
    stubApi();
    const { unmount } = render(<App />);
    await screen.findByText(/Standard shipping is £4.99, free from £50.00/);
    expect(screen.queryByRole('option', { name: /Express/ })).not.toBeInTheDocument();
    unmount();

    stubApi({ configBody: { ...config, features: { expressShipping: true } } });
    render(<App />);
    expect(await screen.findByRole('option', { name: 'Express (£9.99)' })).toBeInTheDocument();
  });

  it('sends the discount code as typed and shows the discount as its own line', async () => {
    const fetchMock = stubApi({
      post: () => json(201, { ...placedOrder, discountCode: 'WELCOME10', discount: 2.5, total: 27.49 }),
    });
    const user = userEvent.setup();
    render(<App />);
    await fillOrder(user);
    await user.type(screen.getByLabelText('Discount code'), ' welcome10 ');
    await user.click(screen.getByRole('button', { name: 'Place order' }));

    const summary = await screen.findByRole('region', { name: 'Order placed' });
    const discount = within(summary).getByText('Discount (WELCOME10)');
    expect(discount.nextElementSibling).toHaveTextContent('-£2.50');
    expect(within(summary).getByText('£25.00')).toBeInTheDocument();
    expect(within(summary).getByText('£27.49')).toBeInTheDocument();

    const post = fetchMock.mock.calls.find(([, options]) => options?.method === 'POST');
    expect(JSON.parse(post[1].body).discountCode).toBe(' welcome10 ');
    expect(screen.getByLabelText('Discount code')).toHaveValue('');
  });

  it('shows no discount line when the order has no discount code', async () => {
    stubApi({ post: () => json(201, { ...placedOrder, discountCode: null, discount: 0 }) });
    const user = userEvent.setup();
    render(<App />);
    await fillOrder(user);
    await user.click(screen.getByRole('button', { name: 'Place order' }));

    const summary = await screen.findByRole('region', { name: 'Order placed' });
    expect(within(summary).queryByText(/Discount/)).not.toBeInTheDocument();
  });

  it('shows the API error message for an invalid discount code and keeps the form', async () => {
    stubApi({
      post: () => json(422, { code: 'DISCOUNT_CODE_INVALID', message: 'Discount code SPRING15 is not valid' }),
    });
    const user = userEvent.setup();
    render(<App />);
    await fillOrder(user);
    await user.type(screen.getByLabelText('Discount code'), 'SPRING15');
    await user.click(screen.getByRole('button', { name: 'Place order' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Discount code SPRING15 is not valid');
    expect(screen.queryByRole('region', { name: 'Order placed' })).not.toBeInTheDocument();
    expect(screen.getByLabelText('Discount code')).toHaveValue('SPRING15');
    expect(screen.getByLabelText('Quantity of Stoneware mug')).toHaveValue(2);
  });
});
