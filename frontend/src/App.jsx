import { useCallback, useEffect, useState } from 'react';
import { getConfig, getProducts, getRecentOrders, placeOrder } from './api.js';
import OrderForm from './components/OrderForm.jsx';
import OrderConfirmation from './components/OrderConfirmation.jsx';
import RecentOrders from './components/RecentOrders.jsx';

export default function App() {
  const [config, setConfig] = useState(null);
  const [products, setProducts] = useState([]);
  const [orders, setOrders] = useState([]);
  const [placed, setPlaced] = useState(null);
  const [error, setError] = useState(null);

  const refresh = useCallback(async () => {
    const [nextProducts, nextOrders] = await Promise.all([getProducts(), getRecentOrders()]);
    setProducts(nextProducts);
    setOrders(nextOrders);
  }, []);

  useEffect(() => {
    Promise.all([getConfig().then(setConfig), refresh()]).catch((e) => setError(e.message));
  }, [refresh]);

  async function submit(order) {
    setError(null);
    try {
      setPlaced(await placeOrder(order));
      await refresh();
      return true;
    } catch (e) {
      setPlaced(null);
      setError(e.message);
      return false;
    }
  }

  return (
    <>
      <header>
        <h1>Orders Desk</h1>
        <p>Place an order for a customer.</p>
      </header>
      <main>
        <section className="panel">
          <h2>New order</h2>
          <OrderForm config={config} products={products} error={error} onError={setError} onSubmit={submit} />
        </section>
        {placed && <OrderConfirmation order={placed} />}
        <section className="panel">
          <h2>Recent orders</h2>
          <RecentOrders orders={orders} />
        </section>
      </main>
    </>
  );
}
