import { Outlet, Link, useNavigate } from 'react-router-dom'
import { ShoppingCart, LogOut, UserCircle, PackageSearch, MessageSquare } from 'lucide-react'
import { useAuthStore } from '../../store/authStore'
import { useCartStore } from '../../store/cartStore'

export const ClientLayout = () => {
  const { user, logout } = useAuthStore()
  const itemCount = useCartStore(s => s.itemCount)
  const navigate = useNavigate()

  const handleLogout = () => { logout(); navigate('/') }

  return (
    <div className="min-h-screen bg-gray-50 flex flex-col">
      <header className="bg-white border-b border-gray-100 sticky top-0 z-40">
        <div className="max-w-7xl mx-auto px-4 h-16 flex items-center gap-4">
          <Link to="/" className="text-xl font-extrabold text-primary-600 shrink-0">ShopMG</Link>

          <nav className="hidden md:flex items-center gap-5 ml-auto">
            <Link to="/products" className="inline-flex items-center gap-2 text-sm text-gray-700 hover:text-primary-600 font-medium">
              <PackageSearch className="w-4 h-4" /> Catalogue
            </Link>
            <Link to="/orders" className="text-sm text-gray-700 hover:text-primary-600 font-medium">Mes commandes</Link>
            <Link to="/messages" className="inline-flex items-center gap-2 text-sm text-gray-700 hover:text-primary-600 font-medium">
              <MessageSquare className="w-4 h-4" /> Messages
            </Link>
            <Link to="/profile" className="inline-flex items-center gap-2 text-sm text-gray-700 hover:text-primary-600 font-medium">
              <UserCircle className="w-4 h-4" /> Profil
            </Link>

            <Link to="/cart" className="relative p-2">
              <ShoppingCart className="w-5 h-5 text-gray-700" />
              {itemCount > 0 && (
                <span className="absolute -top-1 -right-1 bg-primary-600 text-white text-[11px] w-5 h-5 rounded-full flex items-center justify-center font-semibold">
                  {itemCount > 99 ? '99+' : itemCount}
                </span>
              )}
            </Link>

            <div className="flex items-center gap-3 pl-2 border-l border-gray-100">
              <span className="text-sm text-gray-500">{user?.firstName}</span>
              <button onClick={handleLogout} className="btn-secondary inline-flex items-center gap-2">
                <LogOut className="w-4 h-4" /> Déconnexion
              </button>
            </div>
          </nav>
        </div>
      </header>

      <main className="flex-1">
        <Outlet />
      </main>
    </div>
  )
}