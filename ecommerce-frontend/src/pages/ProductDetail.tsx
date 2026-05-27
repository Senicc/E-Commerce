import { useParams, useNavigate } from 'react-router-dom'
import { useState, useEffect } from 'react'
import { api } from '../services/api'
import { useCartStore } from '../store/cartStore'

export const ProductDetail = () => {
  const { slug } = useParams<{ slug: string }>()
  const navigate = useNavigate()
  const addToCart = useCartStore(s => s.increment)
  const [product, setProduct] = useState<any>(null)
  const [loading, setLoading] = useState(true)
  const [selectedVariant, setSelectedVariant] = useState<any>(null)
  const [quantity, setQuantity] = useState(1)
  const [added, setAdded] = useState(false)

  useEffect(() => {
    api.get(`/products/${slug}`).then(r => {
      setProduct(r.data.data)
      if (r.data.data.variants?.length > 0) setSelectedVariant(r.data.data.variants[0])
    }).finally(() => setLoading(false))
  }, [slug])

  const handleAddToCart = async () => {
    if (!selectedVariant) return
    try {
      await api.post('/cart', { variantId: selectedVariant.id, quantity })
      addToCart()
      setAdded(true)
      setTimeout(() => setAdded(false), 2000)
    } catch { navigate('/login') }
  }

  if (loading) return <div style={{ padding: 60, textAlign: 'center' }}>Chargement...</div>
  if (!product) return <div style={{ padding: 60, textAlign: 'center' }}>Produit introuvable</div>

  return (
    <div style={{ maxWidth: 1100, margin: '40px auto', padding: '0 20px', display: 'flex', gap: 48, flexWrap: 'wrap' }}>
      <img 
        src={product.mainImageUrl || `https://placehold.co/500x500/f3f4f6/9ca3af?text=${encodeURIComponent(product.name)}`} 
        alt={product.name}
        style={{ width: 420, height: 420, objectFit: 'cover', borderRadius: 16, flexShrink: 0 }} 
        onError={(e) => { 
          const target = e.target as HTMLImageElement
          const placeholder = `https://placehold.co/500x500/f3f4f6/9ca3af?text=${encodeURIComponent(product.name)}`
          if (target.src !== placeholder) target.src = placeholder
        }}
      />
      <div style={{ flex: 1, minWidth: 280 }}>
        {product.brand && <p style={{ color: '#6b7280', marginBottom: 4 }}>{product.brand}</p>}
        <h1 style={{ fontSize: 28, fontWeight: 700, marginBottom: 12 }}>{product.name}</h1>
        <div style={{ fontSize: 26, fontWeight: 700, color: '#1a56db', marginBottom: 20 }}>
          {product.basePrice?.toLocaleString()} MGA
        </div>
        <p style={{ color: '#374151', lineHeight: 1.7, marginBottom: 24 }}>{product.description}</p>
        {product.variants?.length > 0 && (
          <div style={{ marginBottom: 20 }}>
            <p style={{ fontWeight: 600, marginBottom: 8 }}>Variante</p>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              {product.variants.map((v: any) => (
                <button key={v.id} onClick={() => setSelectedVariant(v)}
                  style={{ padding: '6px 14px', borderRadius: 8, border: `2px solid ${selectedVariant?.id === v.id ? '#1a56db' : '#e5e7eb'}`,
                    background: selectedVariant?.id === v.id ? '#eff6ff' : '#fff', cursor: 'pointer', fontWeight: 500 }}>
                  {v.color || v.size || v.sku}
                </button>
              ))}
            </div>
          </div>
        )}
        <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 24 }}>
          <button onClick={() => setQuantity(q => Math.max(1, q - 1))}
            style={{ width: 36, height: 36, borderRadius: 8, border: '1px solid #e5e7eb', fontSize: 20, cursor: 'pointer', background: '#f9fafb' }}>-</button>
          <span style={{ fontSize: 18, fontWeight: 600, minWidth: 30, textAlign: 'center' }}>{quantity}</span>
          <button onClick={() => setQuantity(q => q + 1)}
            style={{ width: 36, height: 36, borderRadius: 8, border: '1px solid #e5e7eb', fontSize: 20, cursor: 'pointer', background: '#f9fafb' }}>+</button>
        </div>
        <button onClick={handleAddToCart}
          style={{ width: '100%', padding: '14px 0', background: added ? '#059669' : '#1a56db', color: '#fff',
            border: 'none', borderRadius: 12, fontSize: 16, fontWeight: 700, cursor: 'pointer', transition: 'background .3s' }}>
          {added ? '✓ Ajouté au panier !' : 'Ajouter au panier'}
        </button>
      </div>
    </div>
  )
}
export default ProductDetail