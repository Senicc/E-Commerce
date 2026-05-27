import { Outlet, NavLink, useNavigate } from 'react-router-dom'
import {
  LayoutDashboard, Users, Tag,
  Star, ShoppingBag, Package,
  Warehouse, MessageSquare, LogOut, FolderTree
} from 'lucide-react'
import { useAuthStore } from '../../store/authStore'
import clsx from 'clsx'

const navItems = [
  { to: '/admin',             icon: LayoutDashboard, label: 'Tableau de bord' },
  { to: '/admin/orders',      icon: ShoppingBag,     label: 'Commandes' },
  { to: '/admin/products',    icon: Package,         label: 'Catalogue' },
  { to: '/admin/categories',  icon: FolderTree,      label: 'Catégories' },
  { to: '/admin/stock',       icon: Warehouse,       label: 'Gestion Stock' },
  { to: '/admin/users',       icon: Users,           label: 'Utilisateurs' },
  { to: '/admin/coupons',     icon: Tag,             label: 'Coupons' },
  { to: '/admin/reviews',     icon: Star,            label: 'Avis' },
  { to: '/admin/chat',        icon: MessageSquare,   label: 'Support Chat' },
]

export function AdminLayout() {
  const { user, logout } = useAuthStore()
  const navigate = useNavigate()

  return (
    <div className="min-h-screen flex bg-gray-100">
      <aside className="w-60 bg-gray-900 flex flex-col shrink-0">
        <div className="h-16 flex items-center px-6 border-b border-gray-800">
          <span className="text-lg font-bold text-white">ShopMG</span>
          <span className="ml-2 text-xs bg-red-900 text-red-300 px-2 py-0.5 rounded-full font-medium">Admin</span>
        </div>

        <nav className="flex-1 px-3 py-4">
          {navItems.map(({ to, icon: Icon, label }) => (
            <NavLink key={to} to={to} end={to === '/admin'}
              className={({ isActive }) => clsx(
                'flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium transition-colors mb-0.5',
                isActive
                  ? 'bg-primary-600 text-white'
                  : 'text-gray-400 hover:bg-gray-800 hover:text-white'
              )}>
              <Icon className="w-4 h-4 shrink-0" />
              {label}
            </NavLink>
          ))}
        </nav>

        <div className="p-4 border-t border-gray-800">
          <div className="flex items-center gap-3 mb-3">
            <div className="w-8 h-8 rounded-full bg-primary-600 text-white
                            flex items-center justify-center font-semibold text-sm">
              {user?.firstName[0]}
            </div>
            <div className="min-w-0">
              <p className="text-sm font-medium text-white truncate">{user?.firstName}</p>
              <p className="text-xs text-gray-500 truncate">{user?.email}</p>
            </div>
          </div>
          <button onClick={() => { logout(); navigate('/') }}
            className="w-full flex items-center gap-2 text-xs text-gray-500 hover:text-red-400 transition-colors">
            <LogOut className="w-3.5 h-3.5" /> Déconnexion
          </button>
        </div>
      </aside>

      <main className="flex-1 overflow-auto">
        <Outlet />
      </main>
    </div>
  )
}
