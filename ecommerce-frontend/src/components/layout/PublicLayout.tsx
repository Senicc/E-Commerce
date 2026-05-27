import { Outlet, Link, useNavigate } from 'react-router-dom'
import { ShoppingCart, User, Menu, Search, X } from 'lucide-react'
import { useState } from 'react'
import { useAuthStore } from '../../store/authStore'
import { useCartStore } from '../../store/cartStore'

export function PublicLayout() {
  const [menuOpen, setMenuOpen] = useState(false)
  const [search,   setSearch]   = useState('')
  const { user, logout }        = useAuthStore()
  const cartCount               = useCartStore(s => s.itemCount)
  const navigate                = useNavigate()

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault()
    if (search.trim()) navigate(`/products?q=${encodeURIComponent(search)}`)
  }

  const handleLogout = () => { logout(); navigate('/') }

  return (
    <div className="min-h-screen bg-gray-50 flex flex-col">
      {/* ---- Navbar ---- */}
      <header className="bg-white shadow-sm sticky top-0 z-40">
        <div className="max-w-7xl mx-auto px-4 h-16 flex items-center gap-4">

          {/* Logo */}
          <Link to="/" className="text-xl font-bold text-primary-600 shrink-0">
            ShopMG
          </Link>

          {/* Barre de recherche */}
          <form onSubmit={handleSearch} className="hidden md:flex flex-1 max-w-xl">
            <div className="relative w-full">
              <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 w-4 h-4" />
              <input
                type="text"
                value={search}
                onChange={e => setSearch(e.target.value)}
                placeholder="Rechercher un produit..."
                className="w-full pl-10 pr-4 py-2 border border-gray-200 rounded-full text-sm
                           focus:outline-none focus:ring-2 focus:ring-primary-500 focus:border-transparent"
              />
            </div>
          </form>

          <nav className="hidden md:flex items-center gap-6 ml-auto">
            <Link to="/products" className="text-sm text-gray-600 hover:text-primary-600 font-medium">
              Catalogue
            </Link>

            {/* Panier */}
            <Link to="/cart" className="relative p-2">
              <ShoppingCart className="w-5 h-5 text-gray-700" />
              {cartCount > 0 && (
                <span className="absolute -top-1 -right-1 bg-primary-600 text-white
                                 text-xs w-5 h-5 rounded-full flex items-center justify-content-center
                                 font-semibold leading-none pt-0.5 text-center">
                  {cartCount > 99 ? '99+' : cartCount}
                </span>
              )}
            </Link>

            {/* Auth */}
            {user ? (
              <div className="relative group">
                <button className="flex items-center gap-2 text-sm font-medium text-gray-700">
                  {user.avatarUrl
                    ? <img src={user.avatarUrl} className="w-8 h-8 rounded-full object-cover" alt="" />
                    : <div className="w-8 h-8 rounded-full bg-primary-100 text-primary-600
                                      flex items-center justify-center font-semibold text-sm">
                        {user.firstName[0]}
                      </div>
                  }
                  {user.firstName}
                </button>
                {/* Dropdown */}
                <div className="absolute right-0 top-full mt-2 w-48 bg-white border border-gray-100
                                rounded-xl shadow-lg opacity-0 group-hover:opacity-100 pointer-events-none
                                group-hover:pointer-events-auto transition-opacity z-50">
                  <Link to="/orders"  className="block px-4 py-2.5 text-sm hover:bg-gray-50 rounded-t-xl">Mes commandes</Link>
                  <Link to="/messages" className="block px-4 py-2.5 text-sm hover:bg-gray-50">Messagerie</Link>
                  <Link to="/profile" className="block px-4 py-2.5 text-sm hover:bg-gray-50">Mon profil</Link>
                  {(user.role === 'CAISSIER' || user.role === 'ADMIN') && (
                    <Link to="/caissier" className="block px-4 py-2.5 text-sm hover:bg-gray-50 text-primary-600">
                      Espace pro
                    </Link>
                  )}
                  <button onClick={handleLogout}
                    className="w-full text-left px-4 py-2.5 text-sm text-red-500 hover:bg-red-50 rounded-b-xl">
                    Déconnexion
                  </button>
                </div>
              </div>
            ) : (
              <div className="flex items-center gap-2">
                <Link to="/login"    className="text-sm text-gray-600 hover:text-primary-600">Connexion</Link>
                <Link to="/register" className="text-sm bg-primary-600 text-white px-4 py-2 rounded-lg hover:bg-primary-700">
                  S'inscrire
                </Link>
              </div>
            )}
          </nav>

          {/* Mobile menu button */}
          <button className="md:hidden ml-auto" onClick={() => setMenuOpen(o => !o)}>
            {menuOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
          </button>
        </div>

        {/* Mobile menu */}
        {menuOpen && (
          <div className="md:hidden border-t border-gray-100 bg-white px-4 py-3 space-y-2">
            <form onSubmit={handleSearch} className="flex gap-2">
              <input value={search} onChange={e => setSearch(e.target.value)}
                placeholder="Rechercher..."
                className="flex-1 px-3 py-2 border rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-primary-500" />
              <button type="submit" className="px-3 py-2 bg-primary-600 text-white rounded-lg text-sm">OK</button>
            </form>
            <Link to="/products" className="block py-2 text-sm text-gray-700">Catalogue</Link>
            <Link to="/cart"     className="block py-2 text-sm text-gray-700">Panier ({cartCount})</Link>
            {user
              ? <button onClick={handleLogout} className="block py-2 text-sm text-red-500">Déconnexion</button>
              : <Link to="/login" className="block py-2 text-sm text-primary-600">Connexion</Link>}
          </div>
        )}
      </header>

      {/* ---- Contenu ---- */}
      <main className="flex-1">
        <Outlet />
      </main>

      {/* ---- Footer ---- */}
      <footer className="bg-gray-900 text-gray-400 text-sm py-8 mt-12">
        <div className="max-w-7xl mx-auto px-4 text-center">
          <p>© 2025 ShopMG — E-Commerce Madagascar</p>
          <p className="mt-1 text-xs text-gray-600">Paiement sécurisé par Stripe</p>
        </div>
      </footer>
    </div>
  )
}
