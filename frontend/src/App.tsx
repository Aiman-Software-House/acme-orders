import { Link, NavLink, Navigate, Route, Routes } from 'react-router-dom';
import { NewOrderPage } from './pages/NewOrderPage';
import { OrderDetailPage } from './pages/OrderDetailPage';
import { OrdersPage } from './pages/OrdersPage';
import { ProductsPage } from './pages/ProductsPage';

export function App() {
  return (
    <div className="app-shell">
      <header className="app-header">
        <div className="header-inner">
          <Link to="/orders" className="brand">
            ACME Orders
          </Link>
          <nav className="nav" aria-label="Primary">
            <NavLink to="/orders" end className="nav-link">
              Orders
            </NavLink>
            <NavLink to="/orders/new" className="nav-link">
              New Order
            </NavLink>
            <NavLink to="/products" className="nav-link">
              Products
            </NavLink>
          </nav>
        </div>
      </header>
      <main className="main-content">
        <Routes>
          <Route path="/" element={<Navigate to="/orders" replace />} />
          <Route path="/orders" element={<OrdersPage />} />
          <Route path="/orders/new" element={<NewOrderPage />} />
          <Route path="/orders/:id" element={<OrderDetailPage />} />
          <Route path="/products" element={<ProductsPage />} />
        </Routes>
      </main>
    </div>
  );
}

export default App;
