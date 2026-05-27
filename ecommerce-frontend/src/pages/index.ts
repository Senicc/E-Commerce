// Re-exports depuis AllPages.tsx pour que App.tsx compile proprement

export { ProductDetail } from './ProductDetail'

export { CheckoutPage } from './client/CheckoutPage'
export { OrderConfirmation } from './client/OrderConfirmation'
export { OrderDetailPage } from './client/OrderDetailPage'
export { ProfilePage } from './client/ProfilePage'
export { ChatPage } from './client/ChatPage'

export { CaissierDashboard } from './caissier/CaissierDashboard'
export { ManageProducts } from './caissier/ManageProducts'
export { ProductForm } from './caissier/ProductForm'
export { StockPage } from './caissier/StockPage'
export { CaissierChat } from './caissier/CaissierChat'

export { UsersPage } from './admin/UsersPage'
export { CouponsPage } from './admin/CouponsPage'
export { ReviewsModerationPage } from './admin/ReviewsModerationPage'
