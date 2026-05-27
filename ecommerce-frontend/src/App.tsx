import { Routes, Route, Navigate } from 'react-router-dom'
import { useAuthStore } from './store/authStore'

// Layouts
import { PublicLayout }   from './components/layout/PublicLayout'
import { ClientLayout }   from './components/layout/ClientLayout'
import { CaissierLayout } from './components/layout/CaissierLayout'
import { AdminLayout }    from './components/layout/AdminLayout'

// Pages publiques
import { HomePage }       from './pages/HomePage'
import { ProductsPage }   from './pages/ProductsPage'
import { ProductDetail }  from './pages/ProductDetail'
import { LoginPage }      from './pages/auth/LoginPage'
import { RegisterPage }   from './pages/auth/RegisterPage'

// Pages client (connecté)
import { CartPage }             from './pages/client/CartPage'
import { CheckoutPage }         from './pages/client/CheckoutPage'
import { OrdersPage }           from './pages/client/OrdersPage'
import { OrderDetailPage }      from './pages/client/OrderDetailPage'
import { ProfilePage }          from './pages/client/ProfilePage'
import { ChatPage }             from './pages/client/ChatPage'
import { OrderConfirmation }    from './pages/client/OrderConfirmation'

// Pages caissier
import { CaissierDashboard }    from './pages/caissier/CaissierDashboard'
import { ManageOrders }         from './pages/caissier/ManageOrders'
import { ManageProducts }       from './pages/caissier/ManageProducts'
import { ProductForm }          from './pages/caissier/ProductForm'
import { StockPage }            from './pages/caissier/StockPage'
import { CaissierChat }         from './pages/caissier/CaissierChat'

// Pages admin
import { AdminDashboard }       from './pages/admin/AdminDashboard'
import { UsersPage }            from './pages/admin/UsersPage'
import { CouponsPage }          from './pages/admin/CouponsPage'
import { ReviewsModerationPage }from './pages/admin/ReviewsModerationPage'

import { CategoriesPage }         from './pages/admin/CategoriesPage'

// ---- Guards ----
function RequireAuth({ children }: { children: React.ReactNode }) {
  const token = useAuthStore(s => s.accessToken)
  return token ? <>{children}</> : <Navigate to="/login" replace />
}

function RequireRole({ role, children }: { role: string | string[]; children: React.ReactNode }) {
  const user = useAuthStore(s => s.user)
  const roles = Array.isArray(role) ? role : [role]
  if (!user) return <Navigate to="/login" replace />
  if (!roles.includes(user.role)) return <Navigate to="/" replace />
  return <>{children}</>
}

export default function App() {
  return (
    <Routes>

      {/* ========== ROUTES PUBLIQUES ========== */}
      <Route element={<PublicLayout />}>
        <Route path="/"            element={<HomePage />} />
        <Route path="/products"    element={<ProductsPage />} />
        <Route path="/products/:slug" element={<ProductDetail />} />
        <Route path="/login"       element={<LoginPage />} />
        <Route path="/register"    element={<RegisterPage />} />
      </Route>

      {/* ========== ROUTES CLIENT ========== */}
      <Route element={<RequireAuth><ClientLayout /></RequireAuth>}>
        <Route path="/cart"                          element={<CartPage />} />
        <Route path="/checkout"                      element={<CheckoutPage />} />
        <Route path="/orders"                        element={<OrdersPage />} />
        <Route path="/orders/:id"                    element={<OrderDetailPage />} />
        <Route path="/orders/:id/confirmation"       element={<OrderConfirmation />} />
        <Route path="/profile"                       element={<ProfilePage />} />
        <Route path="/messages"                      element={<ChatPage />} />
      </Route>

      {/* ========== ROUTES CAISSIER ========== */}
      <Route element={
        <RequireAuth>
          <RequireRole role={['CAISSIER','ADMIN']}>
            <CaissierLayout />
          </RequireRole>
        </RequireAuth>
      }>
        <Route path="/caissier"                element={<CaissierDashboard />} />
        <Route path="/caissier/orders"         element={<ManageOrders />} />
        <Route path="/caissier/products"       element={<ManageProducts />} />
        <Route path="/caissier/products/new"   element={<ProductForm />} />
        <Route path="/caissier/products/:id"   element={<ProductForm />} />
        <Route path="/caissier/stock"          element={<StockPage />} />
        <Route path="/caissier/chat"           element={<CaissierChat />} />
      </Route>

      {/* ========== ROUTES ADMIN ========== */}
      <Route element={
        <RequireAuth>
          <RequireRole role="ADMIN">
            <AdminLayout />
          </RequireRole>
        </RequireAuth>
      }>
        <Route path="/admin"                   element={<AdminDashboard />} />
        <Route path="/admin/orders"            element={<ManageOrders />} />
        <Route path="/admin/products"          element={<ManageProducts />} />
        <Route path="/admin/products/new"      element={<ProductForm />} />
        <Route path="/admin/products/:id"      element={<ProductForm />} />
        <Route path="/admin/users"             element={<UsersPage />} />
        <Route path="/admin/categories"        element={<CategoriesPage />} />
        <Route path="/admin/coupons"           element={<CouponsPage />} />
        <Route path="/admin/reviews"           element={<ReviewsModerationPage />} />
        <Route path="/admin/stock"             element={<StockPage />} />
        <Route path="/admin/chat"              element={<CaissierChat />} />
      </Route>

      {/* Fallback */}
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
