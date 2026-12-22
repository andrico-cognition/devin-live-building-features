async function request(path, options) {
  const response = await fetch(path, options);
  const body = await response.json();
  if (!response.ok) {
    throw new Error(body.message || 'Something went wrong');
  }
  return body;
}

export const getConfig = () => request('/api/config');
export const getProducts = () => request('/api/products');
export const getRecentOrders = () => request('/api/orders');

export const placeOrder = (order) =>
  request('/api/orders', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(order),
  });
