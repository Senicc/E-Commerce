import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { Link, useNavigate } from 'react-router-dom'
import { Trash2, Plus, Minus, ShoppingBag, ArrowRight } from 'lucide-react'
import toast from 'react-hot-toast'
import { api } from '../../services/api'
import { useCartStore } from '../../store/cartStore'

export function CartPage() {
  const navigate     = useNavigate()
  const queryClient  = useQueryClient()
  const { setCount } = useCartStore()

  const { data: cart, isLoading } = useQuery({
    queryKey: ['cart'],
    queryFn: () => api.get('/cart').then(r => r.data.data),
  })

  const updateQty = useMutation({
    mutationFn: ({ cartItemId, quantity }: { cartItemId: string; quantity: number }) =>
      api.patch(`/cart/${cartItemId}`, null, { params: { quantity } }),
    onSuccess: ({ data }) => {
      queryClient.setQueryData(['cart'], data.data)
      setCount(data.data.itemCount)
    },
    onError: (err: any) => toast.error(err.response?.data?.message || 'Erreur'),
  })

  const removeItem = useMutation({
    mutationFn: (cartItemId: string) => api.delete(`/cart/${cartItemId}`),
    onSuccess: ({ data }) => {
      queryClient.setQueryData(['cart'], data.data)
      setCount(data.data.itemCount)
      toast.success('Article supprimé')
    },
  })

  const clearCart = useMutation({
    mutationFn: () => api.delete('/cart'),
    onSuccess: () => {
      queryClient.setQueryData(['cart'], { items: [], subtotal: 0, itemCount: 0 })
      setCount(0)
      toast.success('Panier vidé')
    },
  })

  const fmt = (n: number) =>
    new Intl.NumberFormat('fr-MG', { style: 'currency', currency: 'MGA', minimumFractionDigits: 0 }).format(n)

  if (isLoading) return (
    <div className="max-w-4xl mx-auto px-4 py-10 space-y-3">
      {[...Array(3)].map((_, i) => <div key={i} className="h-24 bg-gray-100 rounded-xl animate-pulse" />)}
    </div>
  )

  const items = cart?.items || []

  return (
    <div className="max-w-4xl mx-auto px-4 py-10">
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-900">Mon panier</h1>
        {items.length > 0 && (
          <button onClick={() => clearCart.mutate()}
            className="text-sm text-red-500 hover:text-red-600">
            Vider le panier
          </button>
        )}
      </div>

      {items.length === 0 ? (
        <div className="text-center py-20">
          <ShoppingBag className="w-16 h-16 text-gray-200 mx-auto mb-4" />
          <h2 className="text-lg font-semibold text-gray-500">Votre panier est vide</h2>
          <p className="text-sm text-gray-400 mt-1 mb-6">Découvrez nos produits et ajoutez-en au panier</p>
          <Link to="/products"
            className="inline-flex items-center gap-2 px-6 py-3 bg-primary-600 text-white
                       rounded-xl font-semibold text-sm hover:bg-primary-700 transition-colors">
            Voir le catalogue <ArrowRight className="w-4 h-4" />
          </Link>
        </div>
      ) : (
        <div className="flex flex-col lg:flex-row gap-8">
          {/* Liste articles */}
          <div className="flex-1 space-y-3">
            {items.map((item: any) => (
              <div key={item.cartItemId}
                className="flex gap-4 bg-white border border-gray-100 rounded-xl p-4 shadow-sm">
                {/* Image */}
                <div className="w-20 h-20 bg-gray-50 rounded-lg overflow-hidden shrink-0">
                  {item.imageUrl
                    ? <img src={item.imageUrl} alt={item.productName} className="w-full h-full object-cover" />
                    : <div className="w-full h-full flex items-center justify-center">
                        <ShoppingBag className="w-6 h-6 text-gray-300" />
                      </div>
                  }
                </div>

                {/* Infos */}
                <div className="flex-1 min-w-0">
                  <h3 className="text-sm font-semibold text-gray-900 truncate">{item.productName}</h3>
                  {item.variantLabel && (
                    <p className="text-xs text-gray-400 mt-0.5">{item.variantLabel}</p>
                  )}
                  <p className="text-sm font-bold text-primary-600 mt-1">{fmt(item.unitPrice)}</p>

                  {/* Quantité */}
                  <div className="flex items-center gap-3 mt-2">
                    <div className="flex items-center border border-gray-200 rounded-lg overflow-hidden">
                      <button
                        onClick={() => updateQty.mutate({ cartItemId: item.cartItemId, quantity: item.quantity - 1 })}
                        disabled={updateQty.isPending}
                        className="px-2.5 py-1.5 hover:bg-gray-50 text-gray-600 transition-colors">
                        <Minus className="w-3 h-3" />
                      </button>
                      <span className="px-3 py-1.5 text-sm font-semibold border-x border-gray-200 min-w-[2.5rem] text-center">
                        {item.quantity}
                      </span>
                      <button
                        onClick={() => updateQty.mutate({ cartItemId: item.cartItemId, quantity: item.quantity + 1 })}
                        disabled={updateQty.isPending || item.quantity >= item.availableStock}
                        className="px-2.5 py-1.5 hover:bg-gray-50 text-gray-600 transition-colors disabled:opacity-30">
                        <Plus className="w-3 h-3" />
                      </button>
                    </div>
                    <button
                      onClick={() => removeItem.mutate(item.cartItemId)}
                      className="text-gray-400 hover:text-red-500 transition-colors">
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>

                {/* Total ligne */}
                <div className="text-right shrink-0">
                  <p className="text-sm font-bold text-gray-900">{fmt(item.lineTotal)}</p>
                  {!item.isInStock && (
                    <p className="text-xs text-red-500 mt-1">Rupture de stock</p>
                  )}
                </div>
              </div>
            ))}
          </div>

          {/* Récapitulatif commande */}
          <div className="lg:w-72 shrink-0">
            <div className="bg-white border border-gray-100 rounded-xl p-6 shadow-sm sticky top-24">
              <h2 className="font-semibold text-gray-900 mb-4">Récapitulatif</h2>

              <div className="space-y-2 text-sm text-gray-600 mb-4">
                <div className="flex justify-between">
                  <span>Sous-total ({cart?.itemCount} articles)</span>
                  <span>{fmt(cart?.subtotal || 0)}</span>
                </div>
                <div className="flex justify-between">
                  <span>Livraison</span>
                  <span className={cart?.subtotal >= 50000 ? 'text-green-600 font-medium' : ''}>
                    {cart?.subtotal >= 50000 ? 'Gratuite' : fmt(5000)}
                  </span>
                </div>
              </div>

              <div className="border-t border-gray-100 pt-3 mb-5">
                <div className="flex justify-between font-bold text-gray-900">
                  <span>Total</span>
                  <span>{fmt((cart?.subtotal || 0) + (cart?.subtotal >= 50000 ? 0 : 5000))}</span>
                </div>
                {cart?.subtotal < 50000 && (
                  <p className="text-xs text-gray-400 mt-1">
                    Plus que {fmt(50000 - cart?.subtotal)} pour la livraison gratuite
                  </p>
                )}
              </div>

              <button
                onClick={() => navigate('/checkout')}
                className="w-full py-3 bg-primary-600 text-white rounded-xl font-semibold text-sm
                           hover:bg-primary-700 transition-colors flex items-center justify-center gap-2">
                Commander <ArrowRight className="w-4 h-4" />
              </button>

              <Link to="/products"
                className="block text-center text-sm text-gray-400 hover:text-primary-600 mt-3">
                Continuer mes achats
              </Link>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
