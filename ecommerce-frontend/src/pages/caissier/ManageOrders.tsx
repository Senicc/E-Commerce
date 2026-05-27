import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { format } from 'date-fns'
import { fr } from 'date-fns/locale'
import toast from 'react-hot-toast'
import { api } from '../../services/api'
import { ShoppingBag } from 'lucide-react'
import clsx from 'clsx'

const STATUS_CONFIG: Record<string, { label: string; color: string; next?: string[] }> = {
  PENDING:    { label: 'En attente',  color: 'bg-amber-100 text-amber-700',   next: ['CONFIRMED','CANCELLED'] },
  CONFIRMED:  { label: 'Confirmée',  color: 'bg-blue-100 text-blue-700',     next: ['PROCESSING','CANCELLED'] },
  PROCESSING: { label: 'En cours',   color: 'bg-purple-100 text-purple-700', next: ['SHIPPED'] },
  SHIPPED:    { label: 'Expédiée',   color: 'bg-cyan-100 text-cyan-700',     next: ['DELIVERED'] },
  DELIVERED:  { label: 'Livrée',     color: 'bg-green-100 text-green-700',   next: [] },
  CANCELLED:  { label: 'Annulée',    color: 'bg-red-100 text-red-700',       next: [] },
  REFUNDED:   { label: 'Remboursée', color: 'bg-gray-100 text-gray-600',     next: [] },
}

export function ManageOrders() {
  const [filterStatus, setFilterStatus] = useState<string>('')
  const [page, setPage]                  = useState(0)
  const queryClient = useQueryClient()

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ['orders', 'all', filterStatus, page],
    queryFn: () => api.get('/orders/all', {
      params: { status: filterStatus || undefined, page, size: 20 }
    }).then(r => r.data.data),
    refetchInterval: 15_000,
  })

  const updateStatus = useMutation({
    mutationFn: ({ id, status }: { id: string; status: string }) =>
      api.patch(`/orders/${id}/status`, null, { params: { status } }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['orders', 'all'] })
      toast.success('Statut mis à jour')
    },
    onError: (err: any) => toast.error(err.response?.data?.message || 'Erreur'),
  })

  const fmt = (n: number) =>
    new Intl.NumberFormat('fr-MG', { style: 'currency', currency: 'MGA', minimumFractionDigits: 0 }).format(n)

  if (isError) return (
    <div className="p-8 max-w-lg mx-auto text-center mt-12">
      <div className="bg-red-50 p-8 rounded-3xl border border-red-100 shadow-sm">
        <div className="w-16 h-16 bg-red-100 text-red-600 rounded-2xl flex items-center justify-center mx-auto mb-4">
          <ShoppingBag className="w-8 h-8 opacity-20" />
        </div>
        <h2 className="text-xl font-bold text-gray-900 mb-2">Erreur de chargement</h2>
        <p className="text-gray-500 mb-6">Impossible de récupérer les commandes. Vérifiez votre connexion au serveur.</p>
        <button onClick={() => refetch()}
          className="px-6 py-2 bg-gray-900 text-white rounded-xl hover:bg-gray-800 transition-colors font-medium">
          Réessayer
        </button>
      </div>
    </div>
  )

  return (
    <div className="p-8">
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-900">Commandes</h1>
        <div className="flex items-center gap-3">
          <select value={filterStatus} onChange={e => { setFilterStatus(e.target.value); setPage(0) }}
            className="text-sm border border-gray-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-primary-500 font-medium">
            <option value="">Tous les statuts</option>
            {Object.entries(STATUS_CONFIG).map(([k, v]) => (
              <option key={k} value={k}>{v.label}</option>
            ))}
          </select>
        </div>
      </div>

      {isLoading ? (
        <div className="space-y-3">
          {[...Array(6)].map((_, i) => <div key={i} className="h-20 bg-gray-100 rounded-2xl animate-pulse" />)}
        </div>
      ) : (
        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
          <table className="w-full text-sm">
            <thead className="bg-gray-50 border-b border-gray-100">
              <tr>
                {['Commande', 'Client', 'Articles', 'Total', 'Statut', 'Date', 'Actions'].map(h => (
                  <th key={h} className="px-4 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wide">
                    {h}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-50">
              {data?.content?.length > 0 ? (
                data.content.map((order: any) => {
                  const st = STATUS_CONFIG[order.status]
                  const nextStatuses = st?.next || []
                  return (
                    <tr key={order.id} className="hover:bg-gray-50 transition-colors">
                      <td className="px-4 py-3 font-mono font-semibold text-gray-800 text-xs">
                        {order.orderNumber}
                      </td>
                      <td className="px-4 py-3">
                        <p className="font-medium text-gray-900">{order.customer?.fullName || 'Client inconnu'}</p>
                        <p className="text-xs text-gray-400">{order.customer?.email}</p>
                      </td>
                      <td className="px-4 py-3 text-gray-500 text-center font-medium">
                        {order.items?.length || 0}
                      </td>
                      <td className="px-4 py-3 font-bold text-gray-900">{fmt(order.totalAmount)}</td>
                      <td className="px-4 py-3">
                        <span className={clsx('px-2.5 py-1 rounded-full text-[10px] uppercase font-bold tracking-wider', st?.color)}>
                          {st?.label || order.status}
                        </span>
                      </td>
                      <td className="px-4 py-3 text-gray-400 text-xs">
                        {format(new Date(order.createdAt), "dd MMM yyyy", { locale: fr })}
                        <br />
                        <span className="text-[10px]">{format(new Date(order.createdAt), "HH:mm")}</span>
                      </td>
                      <td className="px-4 py-3">
                        {nextStatuses.length > 0 && (
                          <div className="flex gap-1 flex-wrap">
                            {nextStatuses.map(next => (
                              <button key={next}
                                onClick={() => updateStatus.mutate({ id: order.id, status: next })}
                                disabled={updateStatus.isPending}
                                className="px-2 py-1 text-[10px] font-bold uppercase border border-gray-200 rounded
                                           hover:bg-gray-800 hover:text-white hover:border-gray-800 transition-all disabled:opacity-40">
                                → {STATUS_CONFIG[next]?.label}
                              </button>
                            ))}
                          </div>
                        )}
                      </td>
                    </tr>
                  )
                })
              ) : (
                <tr>
                  <td colSpan={7} className="px-4 py-12 text-center text-gray-400">
                    <ShoppingBag className="w-8 h-8 mx-auto mb-2 opacity-20" />
                    Aucune commande trouvée
                  </td>
                </tr>
              )}
            </tbody>
          </table>

          {data?.totalPages > 1 && (
            <div className="flex justify-center gap-2 p-4 border-t border-gray-100">
              <button disabled={data.first} onClick={() => setPage(p => p - 1)}
                className="px-3 py-1.5 border border-gray-200 rounded-lg text-sm disabled:opacity-40 hover:bg-gray-50">
                ← Précédent
              </button>
              <span className="px-3 py-1.5 text-sm text-gray-500">
                {data.page + 1} / {data.totalPages}
              </span>
              <button disabled={data.last} onClick={() => setPage(p => p + 1)}
                className="px-3 py-1.5 border border-gray-200 rounded-lg text-sm disabled:opacity-40 hover:bg-gray-50">
                Suivant →
              </button>
            </div>
          )}
        </div>
      )}
    </div>
  )
}
