import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { ArrowRight, ShoppingBag, Truck, Shield } from 'lucide-react'
import { api } from '../services/api'
import { ProductCard } from '../components/product/ProductCard'

export function HomePage() {
  const { data: featured, isLoading } = useQuery({
    queryKey: ['products', 'featured'],
    queryFn: () => api.get('/products/featured').then(r => r.data.data),
  })

  const { data: categories } = useQuery({
    queryKey: ['categories'],
    queryFn: () => api.get('/categories/roots').then(r => r.data.data),
  })

  return (
    <div>
      {/* ---- Hero ---- */}
      <section className="bg-gradient-to-br from-primary-600 to-primary-800 text-white">
        <div className="max-w-7xl mx-auto px-4 py-20 flex flex-col items-center text-center">
          <h1 className="text-4xl md:text-5xl font-bold mb-4 leading-tight">
            Votre boutique en ligne<br />à Madagascar
          </h1>
          <p className="text-primary-100 text-lg mb-8 max-w-xl">
            Des milliers de produits livrés partout à Madagascar. Paiement sécurisé, service client réactif.
          </p>
          <div className="flex gap-4 flex-wrap justify-center">
            <Link to="/products"
              className="px-6 py-3 bg-white text-primary-700 rounded-xl font-semibold hover:bg-primary-50 transition-colors flex items-center gap-2">
              Voir le catalogue <ArrowRight className="w-4 h-4" />
            </Link>
            <Link to="/register"
              className="px-6 py-3 border border-white/30 text-white rounded-xl font-semibold hover:bg-white/10 transition-colors">
              Créer un compte
            </Link>
          </div>
        </div>
      </section>

      {/* ---- Avantages ---- */}
      <section className="bg-white border-b border-gray-100">
        <div className="max-w-7xl mx-auto px-4 py-8 grid grid-cols-1 md:grid-cols-3 gap-6">
          {[
            { icon: Truck,      title: 'Livraison rapide',      desc: 'Partout à Madagascar sous 48h' },
            { icon: Shield,     title: 'Paiement sécurisé',     desc: 'Stripe certifié PCI-DSS' },
            { icon: ShoppingBag,title: 'Large catalogue',       desc: 'Des milliers de produits' },
          ].map(({ icon: Icon, title, desc }) => (
            <div key={title} className="flex items-center gap-4 p-4 rounded-xl hover:bg-gray-50 transition-colors">
              <div className="w-12 h-12 bg-primary-50 rounded-xl flex items-center justify-center shrink-0">
                <Icon className="w-6 h-6 text-primary-600" />
              </div>
              <div>
                <p className="font-semibold text-gray-900 text-sm">{title}</p>
                <p className="text-gray-500 text-xs mt-0.5">{desc}</p>
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* ---- Catégories ---- */}
      {categories?.length > 0 && (
        <section className="max-w-7xl mx-auto px-4 py-12">
          <h2 className="text-xl font-bold text-gray-900 mb-6">Nos catégories</h2>
          <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-6 gap-3">
            {categories.map((cat: any) => (
              <Link key={cat.id} to={`/products?category=${cat.slug}`}
                className="flex flex-col items-center gap-2 p-4 bg-white border border-gray-100
                           rounded-xl hover:border-primary-200 hover:shadow-sm transition-all group">
                {cat.imageUrl
                  ? <img src={cat.imageUrl} alt={cat.name} className="w-12 h-12 object-cover rounded-lg" />
                  : <div className="w-12 h-12 bg-primary-50 rounded-lg flex items-center justify-center">
                      <ShoppingBag className="w-5 h-5 text-primary-400" />
                    </div>
                }
                <span className="text-xs font-medium text-gray-700 group-hover:text-primary-600 text-center">
                  {cat.name}
                </span>
              </Link>
            ))}
          </div>
        </section>
      )}

      {/* ---- Produits vedettes ---- */}
      <section className="max-w-7xl mx-auto px-4 pb-16">
        <div className="flex items-center justify-between mb-6">
          <h2 className="text-xl font-bold text-gray-900">Produits vedettes</h2>
          <Link to="/products" className="text-sm text-primary-600 hover:underline flex items-center gap-1">
            Voir tout <ArrowRight className="w-3.5 h-3.5" />
          </Link>
        </div>

        {isLoading ? (
          <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
            {[...Array(8)].map((_, i) => (
              <div key={i} className="bg-gray-100 rounded-xl h-64 animate-pulse" />
            ))}
          </div>
        ) : (
          <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
            {featured?.map((product: any) => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>
        )}
      </section>
    </div>
  )
}
