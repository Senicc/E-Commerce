import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { Package, ChevronRight } from 'lucide-react'
import { format } from 'date-fns'
import { fr } from 'date-fns/locale'
import { api } from '../../services/api'
import clsx from 'clsx'

const STATUS_LABELS: Record<string, { label: string; color: string }> = {
  PENDING:    { label: 'En attente',   color: 'bg-amber-100 text-amber-700' },
  CONFIRMED:  { label: 'Confirmée',   color: 'bg-blue-100 text-blue-700' },
  PROCESSING: { label: 'En cours',    color: 'bg-purple-100 text-purple-700' },
  SHIPPED:    { label: 'Expédiée',    color: 'bg-cyan-100 text-cyan-700' },
  DELIVERED:  { label: 'Livrée',      color: 'bg-green-100 text-green-700' },
  CANCELLED:  { label: 'Annulée',     color: 'bg-red-100 text-red-700' },
  REFUNDED:   { label: 'Remboursée',  color: 'bg-gray-100 text-gray-600' },
}

export function OrdersPage() {
  const [page, setPage] = useState(0)

  const { data, isLoading } = useQuery({
    queryKey: ['orders', 'my', page],
    queryFn: () => api.get('/orders/my', { params: { page, size: 10 } }).then(r => r.data.data),
  })

  const fmt = (n: number) =>
    new Intl.NumberFormat('fr-MG', { style: 'currency', currency: 'MGA', minimumFractionDigits: 0 }).format(n)

  return (
    <div className="max-w-3xl mx-auto px-4 py-10">
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Mes commandes</h1>

      {isLoading ? (
        <div className="space-y-3">
          {[...Array(5)].map((_, i) => <div key={i} className="h-20 bg-gray-100 rounded-xl animate-pulse" />)}
        </div>
      ) : data?.content?.length === 0 ? (
        <div className="text-center py-20">
          <Package className="w-16 h-16 text-gray-200 mx-auto mb-4" />
          <h2 className="text-lg font-semibold text-gray-500">Aucune commande</h2>
          <p className="text-sm text-gray-400 mt-1 mb-6">Vous n'avez pas encore passé de commande</p>
          <Link to="/products"
            className="inline-flex items-center gap-2 px-6 py-3 bg-primary-600 text-white
                       rounded-xl font-semibold text-sm hover:bg-primary-700">
            Découvrir le catalogue
          </Link>
        </div>
      ) : (
        <>
          <div className="space-y-3">
            {data?.content?.map((order: any) => {
              const st = STATUS_LABELS[order.status] || { label: order.status, color: 'bg-gray-100 text-gray-600' }
              return (
                <Link key={order.id} to={`/orders/${order.id}`}
                  className="flex items-center gap-4 bg-white border border-gray-100 rounded-xl p-4
                             shadow-sm hover:shadow-md hover:border-gray-200 transition-all group">
                  <div className="w-10 h-10 bg-primary-50 rounded-lg flex items-center justify-center shrink-0">
                    <Package className="w-5 h-5 text-primary-500" />
                  </div>
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center gap-2">
                      <span className="font-semibold text-sm text-gray-900">{order.orderNumber}</span>
                      <span className={clsx('text-xs px-2 py-0.5 rounded-full font-medium', st.color)}>
                        {st.label}
                      </span>
                    </div>
                    <p className="text-xs text-gray-400 mt-0.5">
                      {format(new Date(order.createdAt), "d MMMM yyyy 'à' HH:mm", { locale: fr })}
                      {' · '}{order.items?.length} article{order.items?.length > 1 ? 's' : ''}
                    </p>
                  </div>
                  <div className="text-right shrink-0">
                    <p className="font-bold text-gray-900 text-sm">{fmt(order.totalAmount)}</p>
                    <ChevronRight className="w-4 h-4 text-gray-300 ml-auto mt-1
                                             group-hover:text-primary-500 transition-colors" />
                  </div>
                </Link>
              )
            })}
          </div>

          {data?.totalPages > 1 && (
            <div className="flex justify-center gap-2 mt-6">
              <button disabled={data.first} onClick={() => setPage(p => p - 1)}
                className="px-4 py-2 border border-gray-200 rounded-lg text-sm disabled:opacity-40 hover:bg-gray-50">
                ← Précédent
              </button>
              <span className="px-4 py-2 text-sm text-gray-500">
                Page {data.page + 1} / {data.totalPages}
              </span>
              <button disabled={data.last} onClick={() => setPage(p => p + 1)}
                className="px-4 py-2 border border-gray-200 rounded-lg text-sm disabled:opacity-40 hover:bg-gray-50">
                Suivant →
              </button>
            </div>
          )}
        </>
      )}
    </div>
  )
}
