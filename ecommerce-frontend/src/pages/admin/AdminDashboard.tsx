import { useQuery } from '@tanstack/react-query'
import { api } from '../../services/api'
import {
  AreaChart, Area, XAxis, YAxis, CartesianGrid,
  Tooltip, ResponsiveContainer, BarChart, Bar
} from 'recharts'
import { ShoppingBag, TrendingUp, Package, AlertTriangle } from 'lucide-react'
import { format, parseISO } from 'date-fns'
import { fr } from 'date-fns/locale'

export function AdminDashboard() {
  const { data, isLoading } = useQuery({
    queryKey: ['admin', 'dashboard'],
    queryFn: () => api.get('/admin/dashboard').then(r => r.data.data),
    refetchInterval: 30_000, // Rafraîchir toutes les 30s
  })

  const fmt = (n: number) =>
    new Intl.NumberFormat('fr-MG', { style: 'currency', currency: 'MGA',
      notation: 'compact', minimumFractionDigits: 0 }).format(n)

  if (isLoading) return (
    <div className="p-8 space-y-4">
      {[...Array(4)].map((_, i) => <div key={i} className="h-24 bg-gray-100 rounded-xl animate-pulse" />)}
    </div>
  )

  const revenueData = Object.entries(data?.dailyRevenue || {}).map(([day, revenue]) => ({
    day: format(parseISO(day), 'dd/MM', { locale: fr }),
    revenue: Number(revenue),
  }))

  const statusData = Object.entries(data?.ordersByStatus || {}).map(([status, count]) => ({
    status: status.toLowerCase(),
    count: Number(count),
  }))

  const statusColors: Record<string, string> = {
    pending: '#f59e0b', confirmed: '#3b82f6', processing: '#8b5cf6',
    shipped: '#06b6d4', delivered: '#10b981', cancelled: '#ef4444',
  }

  return (
    <div className="p-8">
      <h1 className="text-2xl font-bold text-gray-900 mb-8">Dashboard</h1>

      {/* ---- KPIs ---- */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5 mb-8">
        {[
          {
            label: 'Commandes ce mois',
            value: data?.ordersThisMonth,
            icon: ShoppingBag,
            color: 'bg-blue-50 text-blue-600',
          },
          {
            label: 'CA ce mois',
            value: fmt(data?.revenueThisMonth || 0),
            icon: TrendingUp,
            color: 'bg-green-50 text-green-600',
          },
          {
            label: 'Produits actifs',
            value: data?.activeProducts,
            icon: Package,
            color: 'bg-purple-50 text-purple-600',
          },
          {
            label: 'Stock faible',
            value: data?.lowStockProducts,
            icon: AlertTriangle,
            color: 'bg-amber-50 text-amber-600',
          },
        ].map(({ label, value, icon: Icon, color }) => (
          <div key={label} className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm">
            <div className="flex items-center justify-between mb-3">
              <span className="text-sm text-gray-500">{label}</span>
              <div className={`w-10 h-10 rounded-xl flex items-center justify-center ${color}`}>
                <Icon className="w-5 h-5" />
              </div>
            </div>
            <p className="text-2xl font-bold text-gray-900">{value ?? '—'}</p>
          </div>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 mb-6">
        {/* ---- Graphe CA ---- */}
        <div className="lg:col-span-2 bg-white rounded-2xl p-6 border border-gray-100 shadow-sm">
          <h2 className="text-base font-semibold text-gray-800 mb-5">Chiffre d'affaires — 30 derniers jours</h2>
          <ResponsiveContainer width="100%" height={220}>
            <AreaChart data={revenueData}>
              <defs>
                <linearGradient id="colorRevenue" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="5%"  stopColor="#1a56db" stopOpacity={0.15} />
                  <stop offset="95%" stopColor="#1a56db" stopOpacity={0} />
                </linearGradient>
              </defs>
              <CartesianGrid strokeDasharray="3 3" stroke="#f0f0f0" />
              <XAxis dataKey="day" tick={{ fontSize: 11 }} />
              <YAxis tick={{ fontSize: 11 }} tickFormatter={v => fmt(v)} />
              <Tooltip formatter={(v: number) => [fmt(v), 'Revenu']} />
              <Area type="monotone" dataKey="revenue" stroke="#1a56db" strokeWidth={2}
                fill="url(#colorRevenue)" />
            </AreaChart>
          </ResponsiveContainer>
        </div>

        {/* ---- Commandes par statut ---- */}
        <div className="bg-white rounded-2xl p-6 border border-gray-100 shadow-sm">
          <h2 className="text-base font-semibold text-gray-800 mb-5">Commandes par statut</h2>
          <ResponsiveContainer width="100%" height={220}>
            <BarChart data={statusData} layout="vertical">
              <XAxis type="number" tick={{ fontSize: 11 }} />
              <YAxis dataKey="status" type="category" tick={{ fontSize: 11 }} width={80} />
              <Tooltip />
              <Bar dataKey="count" radius={[0, 4, 4, 0]}
                fill="#1a56db" />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* ---- Top produits ---- */}
        <div className="bg-white rounded-2xl p-6 border border-gray-100 shadow-sm">
          <h2 className="text-base font-semibold text-gray-800 mb-4">Top 10 produits (30 jours)</h2>
          <div className="space-y-3">
            {data?.topProducts?.map((p: any, i: number) => (
              <div key={i} className="flex items-center justify-between">
                <div className="flex items-center gap-3 min-w-0">
                  <span className="w-6 h-6 rounded-full bg-gray-100 text-gray-500 text-xs
                                   flex items-center justify-center font-semibold shrink-0">
                    {i + 1}
                  </span>
                  <span className="text-sm text-gray-700 truncate">{p.name}</span>
                </div>
                <div className="text-right shrink-0 ml-3">
                  <p className="text-sm font-semibold text-gray-900">{fmt(p.revenue)}</p>
                  <p className="text-xs text-gray-400">{p.qtySold} vendus</p>
                </div>
              </div>
            ))}
          </div>
        </div>

        {/* ---- Alertes stock ---- */}
        <div className="bg-white rounded-2xl p-6 border border-gray-100 shadow-sm">
          <h2 className="text-base font-semibold text-gray-800 mb-4">Alertes stock</h2>
          {data?.stockAlerts?.length === 0 ? (
            <p className="text-sm text-gray-400 py-4 text-center">✓ Tous les stocks sont OK</p>
          ) : (
            <div className="space-y-2">
              {data?.stockAlerts?.map((alert: string, i: number) => (
                <div key={i} className="flex items-center gap-3 p-3 bg-amber-50 rounded-lg">
                  <AlertTriangle className="w-4 h-4 text-amber-500 shrink-0" />
                  <span className="text-sm text-amber-800">{alert}</span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  )
}
