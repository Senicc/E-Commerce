import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useSearchParams } from 'react-router-dom'
import { SlidersHorizontal, X } from 'lucide-react'
import { api } from '../services/api'
import { ProductCard } from '../components/product/ProductCard'

const SORT_OPTIONS = [
  { value: 'newest',     label: 'Plus récents' },
  { value: 'price_asc',  label: 'Prix croissant' },
  { value: 'price_desc', label: 'Prix décroissant' },
  { value: 'rating',     label: 'Mieux notés' },
  { value: 'popular',    label: 'Populaires' },
]

export function ProductsPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const [showFilters, setShowFilters]   = useState(false)
  const [page, setPage]                 = useState(0)

  const q          = searchParams.get('q') || ''
  const categoryId = searchParams.get('categoryId') || ''
  const brand      = searchParams.get('brand') || ''
  const minPrice   = searchParams.get('minPrice') || ''
  const maxPrice   = searchParams.get('maxPrice') || ''
  const sort       = searchParams.get('sort') || 'newest'

  const { data, isLoading, error } = useQuery({
    queryKey: ['products', q, categoryId, brand, minPrice, maxPrice, sort, page],
    queryFn: async () => {
      if (q) {
        return api.get('/products/search', { params: { q, page, size: 20 } }).then(r => r.data.data)
      }
      try {
        return (await api.get('/products/filter', {
          params: {
            categoryId: categoryId || undefined,
            brand: brand || undefined,
            minPrice: minPrice || undefined,
            maxPrice: maxPrice || undefined,
            sort,
            page,
            size: 20,
          },
        })).data.data
      } catch {
        // Fallback si /filter échoue (ex: ancien backend) : liste paginée simple
        return (await api.get('/products', { params: { page, size: 20 } })).data.data
      }
    },
  })

  const { data: brands } = useQuery({
    queryKey: ['brands'],
    // ✅ Utilise le nouvel endpoint dédié au lieu de charger tout le catalogue
    queryFn: () => api.get('/products/brands').then(r => r.data.data as string[]),
    staleTime: 5 * 60 * 1000, // cache 5 minutes
  })

  const updateParam = (key: string, value: string) => {
    const p = new URLSearchParams(searchParams)
    value ? p.set(key, value) : p.delete(key)
    p.delete('page')
    setSearchParams(p)
    setPage(0)
  }

  const clearFilters = () => {
    setSearchParams({})
    setPage(0)
  }

  const hasFilters = q || categoryId || brand || minPrice || maxPrice

  return (
    <div className="max-w-7xl mx-auto px-4 py-8">
      {/* Header */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-xl font-bold text-gray-900">
            {q ? `Résultats pour "${q}"` : 'Catalogue'}
          </h1>
          {data && (
            <p className="text-sm text-gray-500 mt-0.5">{data.totalElements} produits</p>
          )}
        </div>
        <div className="flex items-center gap-3">
          {hasFilters && (
            <button onClick={clearFilters}
              className="flex items-center gap-1.5 text-xs text-red-500 hover:text-red-600">
              <X className="w-3.5 h-3.5" /> Effacer les filtres
            </button>
          )}
          <select value={sort} onChange={e => updateParam('sort', e.target.value)}
            className="text-sm border border-gray-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-primary-500">
            {SORT_OPTIONS.map(o => <option key={o.value} value={o.value}>{o.label}</option>)}
          </select>
          <button onClick={() => setShowFilters(s => !s)}
            className="flex items-center gap-2 text-sm border border-gray-200 rounded-lg px-3 py-2 hover:bg-gray-50">
            <SlidersHorizontal className="w-4 h-4" /> Filtres
          </button>
        </div>
      </div>

      <div className="flex gap-8">
        {/* Filtres latéraux */}
        {showFilters && (
          <aside className="w-56 shrink-0 space-y-6">
            {/* Prix */}
            <div>
              <p className="text-sm font-semibold text-gray-700 mb-3">Prix (MGA)</p>
              <div className="space-y-2">
                <input type="number" placeholder="Min" value={minPrice}
                  onChange={e => updateParam('minPrice', e.target.value)}
                  className="w-full px-3 py-2 border border-gray-200 rounded-lg text-sm
                             focus:outline-none focus:ring-2 focus:ring-primary-500" />
                <input type="number" placeholder="Max" value={maxPrice}
                  onChange={e => updateParam('maxPrice', e.target.value)}
                  className="w-full px-3 py-2 border border-gray-200 rounded-lg text-sm
                             focus:outline-none focus:ring-2 focus:ring-primary-500" />
              </div>
            </div>
            {/* Marque */}
            {brands && brands.length > 0 && (
              <div>
                <p className="text-sm font-semibold text-gray-700 mb-3">Marque</p>
                <div className="space-y-1.5 max-h-48 overflow-y-auto">
                  <label className="flex items-center gap-2 cursor-pointer">
                    <input type="radio" name="brand" value="" checked={!brand}
                      onChange={() => updateParam('brand', '')} className="text-primary-600" />
                    <span className="text-sm text-gray-600">Toutes</span>
                  </label>
                  {brands.map((b: string) => (
                    <label key={b} className="flex items-center gap-2 cursor-pointer">
                      <input type="radio" name="brand" value={b} checked={brand === b}
                        onChange={() => updateParam('brand', b)} className="text-primary-600" />
                      <span className="text-sm text-gray-600">{b}</span>
                    </label>
                  ))}
                </div>
              </div>
            )}
          </aside>
        )}

        {/* Grille produits */}
        <div className="flex-1">
          {isLoading ? (
            <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
              {[...Array(12)].map((_, i) => (
                <div key={i} className="bg-gray-100 rounded-xl h-64 animate-pulse" />
              ))}
            </div>
          ) : error ? (
            <div className="text-center py-16 text-gray-500">
              <p className="text-lg font-semibold">Impossible de charger le catalogue</p>
              <p className="text-sm mt-1">Vérifie que le backend est démarré et que `VITE_API_URL` est correct.</p>
            </div>
          ) : data?.content?.length === 0 ? (
            <div className="text-center py-16 text-gray-400">
              <p className="text-lg">Aucun produit trouvé</p>
              <p className="text-sm mt-1">Essayez d'autres termes de recherche</p>
            </div>
          ) : (
            <>
              <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                {data?.content?.map((product: any) => (
                  <ProductCard key={product.id} product={product} />
                ))}
              </div>
              {/* Pagination */}
              {data && data.totalPages > 1 && (
                <div className="flex justify-center gap-2 mt-8">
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
      </div>
    </div>
  )
}
