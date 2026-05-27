import { Link } from 'react-router-dom'
import { ShoppingCart, Star } from 'lucide-react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import toast from 'react-hot-toast'
import { api } from '../../services/api'
import { useAuthStore } from '../../store/authStore'
import { useCartStore } from '../../store/cartStore'

interface Product {
  id: string; name: string; slug: string; basePrice: number
  comparePrice?: number; mainImageUrl?: string | null; avgRating: number
  reviewCount: number; brand?: string; isOnSale: boolean; totalStock: number
  variants?: Array<{ id: string; stockQuantity: number; isInStock: boolean }>
  images?: Array<{ id: string; url: string; altText?: string | null; isPrimary: boolean }>
}

export function ProductCard({ product }: { product: Product }) {
  const { user }    = useAuthStore()
  const { increment } = useCartStore()
  const queryClient = useQueryClient()

  const firstVariant = product.variants?.find(v => v.isInStock)

  const addToCart = useMutation({
    mutationFn: () => api.post('/cart/add', null, {
      params: { variantId: firstVariant?.id, quantity: 1 }
    }),
    onSuccess: () => {
      increment()
      queryClient.invalidateQueries({ queryKey: ['cart'] })
      toast.success('Ajouté au panier !')
    },
    onError: (err: any) => toast.error(err.response?.data?.message || 'Erreur'),
  })

  const handleAddToCart = (e: React.MouseEvent) => {
    e.preventDefault()
    if (!user) { toast('Connectez-vous pour ajouter au panier'); return }
    if (!firstVariant) return
    addToCart.mutate()
  }

  const formatPrice = (n: number) =>
    new Intl.NumberFormat('fr-MG', { style: 'currency', currency: 'MGA', minimumFractionDigits: 0 }).format(n)

  return (
    <Link to={`/products/${product.slug}`}
      className="group bg-white border border-gray-100 rounded-xl overflow-hidden
                 hover:shadow-md hover:border-gray-200 transition-all flex flex-col">

      {/* Image — priorité : mainImageUrl → image primaire → première image → placeholder */}
      <div className="relative aspect-square bg-gray-50 overflow-hidden">
        {(() => {
          const imgUrl =
            product.mainImageUrl ||
            product.images?.find(i => i.isPrimary)?.url ||
            product.images?.[0]?.url ||
            null
          
          const placeholder = `https://placehold.co/400x400/f3f4f6/9ca3af?text=${encodeURIComponent(product.name)}`
          
          return (
            <img 
              src={imgUrl || placeholder} 
              alt={product.name}
              className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
              onError={(e) => { 
                const target = e.target as HTMLImageElement
                if (target.src !== placeholder) target.src = placeholder 
              }} 
            />
          )
        })()}
        {product.isOnSale && (
          <span className="absolute top-2 left-2 bg-red-500 text-white text-xs font-bold px-2 py-0.5 rounded-full">
            Promo
          </span>
        )}
        {product.totalStock === 0 && (
          <div className="absolute inset-0 bg-white/70 flex items-center justify-center">
            <span className="text-sm font-semibold text-gray-500">Rupture de stock</span>
          </div>
        )}
      </div>

      {/* Infos */}
      <div className="p-3 flex flex-col flex-1">
        {product.brand && (
          <span className="text-xs text-gray-400 uppercase tracking-wide">{product.brand}</span>
        )}
        <h3 className="text-sm font-medium text-gray-800 line-clamp-2 mt-0.5 flex-1">
          {product.name}
        </h3>

        {/* Note */}
        {product.reviewCount > 0 && (
          <div className="flex items-center gap-1 mt-1">
            <Star className="w-3.5 h-3.5 text-amber-400 fill-amber-400" />
            <span className="text-xs text-gray-500">{product.avgRating} ({product.reviewCount})</span>
          </div>
        )}

        {/* Prix */}
        <div className="flex items-center gap-2 mt-2">
          <span className="font-bold text-gray-900 text-sm">{formatPrice(product.basePrice)}</span>
          {product.comparePrice && (
            <span className="text-xs text-gray-400 line-through">{formatPrice(product.comparePrice)}</span>
          )}
        </div>

        {/* Bouton panier */}
        <button
          onClick={handleAddToCart}
          disabled={product.totalStock === 0 || addToCart.isPending}
          className="mt-3 w-full flex items-center justify-center gap-2 py-2 bg-primary-600 text-white
                     rounded-lg text-xs font-semibold hover:bg-primary-700 transition-colors
                     disabled:bg-gray-200 disabled:text-gray-400 disabled:cursor-not-allowed">
          <ShoppingCart className="w-3.5 h-3.5" />
          {addToCart.isPending ? '...' : product.totalStock === 0 ? 'Indisponible' : 'Ajouter'}
        </button>
      </div>
    </Link>
  )
}
