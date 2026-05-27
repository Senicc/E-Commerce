import React, { useEffect, useMemo, useState, useCallback } from 'react'
import { useChat } from '../../hooks/useChat'

import { Link, useNavigate, useParams } from 'react-router-dom'
import { api } from '../../services/api'
import { productApi } from '../../services/productApi'
import toast from 'react-hot-toast'
import { ArrowDown, ArrowUp, Image as ImageIcon, Star, Trash2, Upload } from 'lucide-react'

import { ShoppingBag, Package, Warehouse, LayoutDashboard, TrendingUp, AlertTriangle } from 'lucide-react'

// ---- CaissierDashboard ----
export const CaissierDashboard = () => {
  const [stats, setStats] = useState<any>(null)
  useEffect(() => { api.get('/admin/dashboard').then(r => setStats(r.data.data)) }, [])

  const cards = [
    { label: 'En attente', value: stats?.ordersByStatus?.PENDING || 0, color: 'text-amber-600', bg: 'bg-amber-50', icon: ShoppingBag },
    { label: 'Commandes (mois)', value: stats?.ordersThisMonth || 0, color: 'text-blue-600', bg: 'bg-blue-50', icon: LayoutDashboard },
    { label: 'Revenu (mois)', value: stats?.revenueThisMonth ? `${stats.revenueThisMonth.toLocaleString()} MGA` : '—', color: 'text-green-600', bg: 'bg-green-50', icon: TrendingUp },
    { label: 'Alertes stock', value: stats?.lowStockProducts ?? '—', color: 'text-red-600', bg: 'bg-red-50', icon: AlertTriangle },
  ]

  return (
    <div className="p-8 max-w-7xl mx-auto">
      <div className="mb-8">
        <h1 className="text-2xl font-bold text-gray-900">Dashboard Caissier</h1>
        <p className="text-sm text-gray-500 mt-1">Bienvenue dans votre espace de gestion opérationnelle.</p>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5 mb-10">
        {cards.map(s => (
          <div key={s.label} className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm transition-hover hover:shadow-md">
            <div className="flex items-center justify-between mb-4">
              <div className={`w-10 h-10 rounded-xl flex items-center justify-center ${s.bg} ${s.color}`}>
                <s.icon className="w-5 h-5" />
              </div>
              <span className="text-xs font-bold text-gray-400 uppercase tracking-wider">{s.label}</span>
            </div>
            <p className="text-2xl font-bold text-gray-900">{s.value}</p>
          </div>
        ))}
      </div>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <Link to="/caissier/orders" className="flex items-center justify-between p-6 bg-primary-600 text-white rounded-2xl shadow-lg shadow-primary-100 hover:bg-primary-700 transition-all group">
          <div>
            <p className="font-bold text-lg">Commandes</p>
            <p className="text-primary-100 text-xs">Gérer les ventes et statuts</p>
          </div>
          <ShoppingBag className="w-8 h-8 opacity-20 group-hover:opacity-40 transition-opacity" />
        </Link>
        <Link to="/caissier/products" className="flex items-center justify-between p-6 bg-white border border-gray-100 rounded-2xl shadow-sm hover:border-primary-200 transition-all group">
          <div>
            <p className="font-bold text-lg text-gray-900">Produits</p>
            <p className="text-gray-400 text-xs">Catalogue et fiches produits</p>
          </div>
          <Package className="w-8 h-8 text-gray-200 group-hover:text-primary-200 transition-colors" />
        </Link>
        <Link to="/caissier/stock" className="flex items-center justify-between p-6 bg-white border border-gray-100 rounded-2xl shadow-sm hover:border-primary-200 transition-all group">
          <div>
            <p className="font-bold text-lg text-gray-900">Inventaire</p>
            <p className="text-gray-400 text-xs">Mise à jour des stocks</p>
          </div>
          <Warehouse className="w-8 h-8 text-gray-200 group-hover:text-primary-200 transition-colors" />
        </Link>
      </div>
    </div>
  )
}

// ---- ManageProducts ----
export const ManageProducts = () => {
  const [products, setProducts] = useState<any[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    api.get('/products?size=50').then(r => setProducts(r.data.data?.content || [])).finally(() => setLoading(false))
  }, [])

  const toggleActive = async (id: string, active: boolean) => {
    // Backend update expects ProductRequest shape; build a compatible payload.
    const current = products.find(p => p.id === id)
    if (!current) return
    const payload = {
      name: current.name,
      categoryId: current.category?.id ?? null,
      description: current.description ?? null,
      shortDesc: current.shortDesc ?? null,
      basePrice: current.basePrice,
      comparePrice: current.comparePrice ?? null,
      costPrice: current.costPrice ?? null,
      brand: current.brand ?? null,
      mainImageUrl: current.mainImageUrl ?? null,
      isActive: !active,
      isFeatured: Boolean(current.isFeatured),
      tags: current.tags ?? [],
      variants: null,
    }
    await api.put(`/products/${id}`, payload)
    setProducts(p => p.map(pr => pr.id === id ? { ...pr, isActive: !active } : pr))
  }

  if (loading) return <div style={{ padding: 60, textAlign: 'center' }}>Chargement...</div>

  return (
    <div className="max-w-7xl mx-auto px-4 py-8">
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-extrabold">Produits</h1>
          <p className="text-sm text-gray-500 mt-1">Gestion catalogue, stock, et publication</p>
        </div>
        <Link to="/caissier/products/new" className="btn-primary">+ Nouveau produit</Link>
      </div>

      <div className="card overflow-hidden">
        <table className="w-full border-collapse">
          <thead className="bg-gray-50 border-b border-gray-100">
            <tr>
              {['Produit', 'Marque', 'Prix', 'Stock', 'Statut', 'Actions'].map(h => (
                <th key={h} className="px-4 py-3 text-left text-xs font-semibold text-gray-500 uppercase">{h}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {products.map(p => (
              <tr key={p.id} className="border-b border-gray-50 hover:bg-gray-50/50">
                <td className="px-4 py-3">
                  <div className="flex items-center gap-3">
                    <img
                      src={p.mainImageUrl || p.images?.find((i: any) => i.isPrimary)?.url || 'https://placehold.co/80x80?text=IMG'}
                      className="w-10 h-10 rounded-lg object-cover bg-gray-100"
                      alt=""
                    />
                    <div className="min-w-0">
                      <p className="font-semibold truncate">{p.name}</p>
                      <p className="text-xs text-gray-500 truncate">{p.slug}</p>
                    </div>
                  </div>
                </td>
                <td className="px-4 py-3 text-sm text-gray-600">{p.brand || '-'}</td>
                <td className="px-4 py-3 text-sm">{p.basePrice?.toLocaleString()} MGA</td>
                <td className="px-4 py-3 text-sm">{p.totalStock ?? '-'}</td>
                <td className="px-4 py-3">
                  <span className={p.isActive ? 'badge bg-green-100 text-green-700' : 'badge bg-red-100 text-red-700'}>
                    {p.isActive ? 'Actif' : 'Inactif'}
                  </span>
                </td>
                <td className="px-4 py-3">
                  <div className="flex flex-wrap gap-2">
                    <Link to={`/caissier/products/${p.id}`} className="btn-secondary">Modifier</Link>
                    <button onClick={() => toggleActive(p.id, p.isActive)} className="btn-secondary">
                      {p.isActive ? 'Désactiver' : 'Activer'}
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}

// ---- ProductForm ----
export const ProductForm = () => {
  const { id } = useParams()
  const navigate = useNavigate()
  const [form, setForm] = useState<any>({
    name: '',
    description: '',
    basePrice: '',
    brand: '',
    mainImageUrl: '',
    initialStock: '',
    isActive: true,
    isFeatured: false,
  })
  const [loading, setLoading] = useState(false)
  const [product, setProduct] = useState<any>(null)
  const [imagesUploading, setImagesUploading] = useState(false)
  const [imageAlt, setImageAlt] = useState('')
  const [categories, setCategories] = useState<any[]>([])
  const isEdit = Boolean(id)

  useEffect(() => {
    api.get('/categories').then((r: any) => setCategories(r.data.data || []))
  }, [])

  useEffect(() => {
    if (!isEdit) return
    // Backend exposes GET by slug; current UI routes use id.
    // Many existing datasets use UUID as slug in dev; keep fallback.
    productApi.getById(String(id)).then(p => {
      setProduct(p)
      setForm({
        name: p.name,
        description: p.description || '',
        basePrice: p.basePrice,
        brand: p.brand || '',
        isActive: p.isActive,
        isFeatured: p.isFeatured,
        categoryId: p.category?.id || null,
        shortDesc: p.shortDesc || null,
        comparePrice: p.comparePrice || null,
        costPrice: p.costPrice || null,
        mainImageUrl: p.mainImageUrl || '',
        initialStock: p.totalStock || 0,
        tags: p.tags || [],
      })
    }).catch(err => {
      toast.error(err?.response?.data?.message || 'Impossible de charger le produit')
    })
  }, [id])

  const buildProductPayload = () => {
    const n = (v: any) => (v === '' || v === undefined || v === null ? null : Number(v))
    const basePriceNum = n(form.basePrice)
    if (basePriceNum === null || Number.isNaN(basePriceNum) || basePriceNum < 0) {
      throw new Error('Prix de base invalide')
    }
    return {
      name: String(form.name || '').trim(),
      categoryId: form.categoryId || null,
      description: form.description || null,
      shortDesc: form.shortDesc || null,
      basePrice: basePriceNum,
      comparePrice: n(form.comparePrice),
      costPrice: n(form.costPrice),
      brand: form.brand || null,
      mainImageUrl: form.mainImageUrl || null,
      isActive: Boolean(form.isActive),
      isFeatured: Boolean(form.isFeatured),
      tags: Array.isArray(form.tags) ? form.tags : [],
      variants: isEdit && product?.variants?.length === 1
        ? [{ sku: product.variants[0].sku, stockQuantity: n(form.initialStock) || 0, isActive: true }]
        : (!isEdit ? [{ sku: 'SYS-' + Date.now(), stockQuantity: n(form.initialStock) || 0, isActive: true }] : null),
    }
  }

  const handleSubmit = async (e: any) => {
    e.preventDefault(); setLoading(true)
    try {
      const payload = buildProductPayload()
      if (isEdit) {
        await productApi.update(String(id), payload)
        toast.success('Produit mis à jour')
        const p = await productApi.getById(String(id))
        setProduct(p)
      } else {
        const createdProduct = await productApi.create(payload)
        toast.success('Produit créé')
        navigate(`/caissier/products/${createdProduct.id}`)
      }
    } catch (err: any) {
      const msg = err?.message && err.message !== 'Erreur'
        ? err.message
        : (err.response?.data?.message || 'Erreur')
      toast.error(msg)
    } finally { setLoading(false) }
  }

  const field = (label: string, key: string, type = 'text') => (
    <div key={key} className="mb-4">
      <label className="block font-semibold mb-1.5 text-sm">{label}</label>
      <input
        type={type}
        value={(form as any)[key]}
        onChange={e => setForm((f: any) => ({ ...f, [key]: e.target.value }))}
        className="input"
      />
    </div>
  )

  const images = useMemo(() => (product?.images || []) as Array<any>, [product])

  const uploadImages = async (files: FileList | null) => {
    if (!files || files.length === 0) return
    if (!isEdit) {
      toast.error('Crée le produit avant d’ajouter des images')
      return
    }
    setImagesUploading(true)
    try {
      // upload sequentially (Cloudinary + DB)
      for (const file of Array.from(files)) {
        const up = await productApi.uploadFile(file, 'products')
        const shouldBePrimary = images.length === 0 && !product?.mainImageUrl
        const updated = await productApi.addImage(String(id), {
          url: up.url,
          altText: imageAlt || file.name,
          isPrimary: shouldBePrimary,
        })
        setProduct(updated)
      }
      toast.success('Image(s) ajoutée(s)')
      setImageAlt('')
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Erreur upload image')
    } finally {
      setImagesUploading(false)
    }
  }

  const setPrimary = async (imageId: string) => {
    try {
      const updated = await productApi.setPrimaryImage(String(id), imageId)
      setProduct(updated)
      toast.success('Image principale mise à jour')
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Erreur')
    }
  }

  const removeImage = async (imageId: string) => {
    if (!confirm('Supprimer cette image ?')) return
    try {
      const updated = await productApi.deleteImage(String(id), imageId)
      setProduct(updated)
      toast.success('Image supprimée')
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Erreur')
    }
  }

  const reorder = async (fromIndex: number, direction: -1 | 1) => {
    const toIndex = fromIndex + direction
    if (toIndex < 0 || toIndex >= images.length) return
    const copy = [...images]
    const [moved] = copy.splice(fromIndex, 1)
    copy.splice(toIndex, 0, moved)
    try {
      const updated = await productApi.reorderImages(String(id), copy.map(i => i.id))
      setProduct(updated)
    } catch (err: any) {
      toast.error(err?.response?.data?.message || "Erreur ré-ordre")
    }
  }

  return (
    <div className="max-w-5xl mx-auto px-4 py-8">
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-extrabold">{isEdit ? 'Modifier le produit' : 'Nouveau produit'}</h1>
          <p className="text-sm text-gray-500 mt-1">Produit, images, et publication</p>
        </div>
        <button onClick={() => navigate('/caissier/products')} className="btn-secondary">Retour</button>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 flex flex-col gap-6">
          <form onSubmit={handleSubmit} className="card p-6">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {field('Nom du produit', 'name')}
            {field('Marque', 'brand')}
            {field('Prix de base (MGA)', 'basePrice', 'number')}
            {(!isEdit || (product?.variants?.length === 1)) && field('Stock (Quantité)', 'initialStock', 'number')}
            {field('URL Image Principale (Optionnel)', 'mainImageUrl')}
            <div className="mb-4">
              <label className="block font-semibold mb-1.5 text-sm">Catégorie</label>
              <select
                value={form.categoryId || ''}
                onChange={e => setForm((f: any) => ({ ...f, categoryId: e.target.value || null }))}
                className="input"
              >
                <option value="">-- Sans catégorie --</option>
                {categories.map((c: any) => (
                  <option key={c.id} value={c.id}>{c.name}</option>
                ))}
              </select>
            </div>
            <div className="mb-4">
              <label className="block font-semibold mb-1.5 text-sm">Description</label>
              <textarea
                value={form.description}
                onChange={e => setForm((f: any) => ({ ...f, description: e.target.value }))}
                rows={5}
                className="input"
              />
            </div>
          </div>

          <div className="flex flex-wrap gap-4 mb-5">
            <label className="inline-flex items-center gap-2 text-sm">
              <input type="checkbox" checked={form.isActive} onChange={e => setForm((f: any) => ({ ...f, isActive: e.target.checked }))} />
              Actif
            </label>
            <label className="inline-flex items-center gap-2 text-sm">
              <input type="checkbox" checked={form.isFeatured} onChange={e => setForm((f: any) => ({ ...f, isFeatured: e.target.checked }))} />
              Vedette
            </label>
          </div>

          <div className="flex gap-3">
            <button type="submit" disabled={loading} className="btn-primary flex-1">
              {loading ? 'Enregistrement...' : isEdit ? 'Mettre à jour' : 'Créer le produit'}
            </button>
            <button type="button" onClick={() => navigate('/caissier/products')} className="btn-secondary">
              Annuler
            </button>
          </div>
        </form>

        {/* Section stock inline (mode édition) */}
        {isEdit && product?.variants && product.variants.length > 0 && (
          <div className="card p-6">
            <h2 className="font-bold mb-4 text-sm">Stock par variante</h2>
            <div className="space-y-3">
              {product.variants.map((v: any) => (
                <VariantStockRow
                  key={v.id}
                  variant={v}
                  onUpdated={() =>
                    productApi.getById(String(id)).then(p => setProduct(p))
                  }
                />
              ))}
            </div>
          </div>
        )}
        </div>

        <div className="card p-6">
          <div className="flex items-center justify-between mb-3">
            <h2 className="font-bold">Images</h2>
            <span className="badge bg-gray-100 text-gray-700">{images.length}</span>
          </div>

          {!isEdit && (
            <div className="text-sm text-gray-600 bg-yellow-50 border border-yellow-100 rounded-xl p-3">
              Crée d’abord le produit pour gérer ses images.
            </div>
          )}

          {isEdit && (
            <>
              <div className="mb-3">
                <label className="block text-xs font-semibold text-gray-600 mb-1">Texte alternatif (optionnel)</label>
                <input value={imageAlt} onChange={e => setImageAlt(e.target.value)} className="input" placeholder="ex: Vue de face" />
              </div>

              <label className="btn-secondary w-full inline-flex items-center justify-center gap-2 cursor-pointer mb-4">
                <Upload className="w-4 h-4" />
                {imagesUploading ? 'Upload...' : 'Ajouter des images'}
                <input
                  type="file"
                  accept="image/*"
                  multiple
                  disabled={imagesUploading}
                  onChange={e => uploadImages(e.target.files)}
                  className="hidden"
                />
              </label>

              {images.length === 0 ? (
                <div className="text-sm text-gray-500 flex items-center gap-2">
                  <ImageIcon className="w-4 h-4" /> Aucune image pour ce produit.
                </div>
              ) : (
                <div className="space-y-3">
                  {images.map((img: any, idx: number) => (
                    <div key={img.id} className="flex items-center gap-3 p-2 border border-gray-100 rounded-xl">
                      <img src={img.url} alt={img.altText || ''} className="w-14 h-14 rounded-lg object-cover bg-gray-50" />
                      <div className="min-w-0 flex-1">
                        <p className="text-sm font-semibold truncate">{img.altText || 'Image'}</p>
                        <div className="flex items-center gap-2 mt-1">
                          {img.isPrimary ? (
                            <span className="badge bg-primary-100 text-primary-700 inline-flex items-center gap-1">
                              <Star className="w-3 h-3" /> Principale
                            </span>
                          ) : (
                            <button type="button" onClick={() => setPrimary(img.id)} className="text-xs text-primary-600 hover:underline">
                              Définir principale
                            </button>
                          )}
                        </div>
                      </div>

                      <div className="flex items-center gap-1">
                        <button type="button" onClick={() => reorder(idx, -1)} className="p-2 hover:bg-gray-50 rounded-lg" aria-label="Monter">
                          <ArrowUp className="w-4 h-4" />
                        </button>
                        <button type="button" onClick={() => reorder(idx, 1)} className="p-2 hover:bg-gray-50 rounded-lg" aria-label="Descendre">
                          <ArrowDown className="w-4 h-4" />
                        </button>
                        <button type="button" onClick={() => removeImage(img.id)} className="p-2 hover:bg-red-50 text-red-600 rounded-lg" aria-label="Supprimer">
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </>
          )}
        </div>
      </div>
    </div>
  )
}

// ---- StockPage ----
export const StockPage = () => {
  const [rows, setRows] = useState<any[]>([])
  const [loading, setLoading] = useState(true)
  const [tab, setTab] = useState<'low' | 'all'>('low')
  const [search, setSearch] = useState('')

  const load = useCallback(() => {
    setLoading(true)
    api.get('/products', { params: { size: 200, page: 0 } })
      .then(r => {
        const products = r.data.data?.content || []
        const flat = products.flatMap((p: any) =>
          (p.variants || []).map((v: any) => {
            const th = typeof v.lowStockThreshold === 'number' ? v.lowStockThreshold : 5
            const low = v.isLowStock === true || v.stockQuantity === 0 || v.stockQuantity <= th
            return {
              ...v,
              productName: p.name,
              productId: p.id,
              lowStockThreshold: th,
              _lowFlag: low,
            }
          })
        )
        setRows(flat)
      })
      .catch(() => toast.error('Impossible de charger les variantes'))
      .finally(() => setLoading(false))
  }, [])

  useEffect(() => { load() }, [load])

  const shown = useMemo(() => {
    const q = search.trim().toLowerCase()
    let list = tab === 'low' ? rows.filter(r => r._lowFlag) : rows
    if (q) {
      list = list.filter((r: any) =>
        (r.sku || '').toLowerCase().includes(q) ||
        (r.productName || '').toLowerCase().includes(q) ||
        String(r.stockQuantity ?? '').includes(q) ||
        (r.color || '').toLowerCase().includes(q) ||
        (r.size || '').toLowerCase().includes(q)
      )
    }
    return list
  }, [rows, tab, search])

  const updateStock = async (variantId: string, qty: number) => {
    try {
      await api.patch(`/products/variants/${variantId}/stock`, null, { params: { quantity: qty } })
      setRows(list => list.map(x => {
        if (x.id !== variantId) return x
        const th = x.lowStockThreshold ?? 5
        const low = qty === 0 || qty <= th
        return { ...x, stockQuantity: qty, isLowStock: low, _lowFlag: low }
      }))
      toast.success('Stock mis à jour')
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur mise à jour stock')
    }
  }

  if (loading) return <div className="max-w-7xl mx-auto px-4 py-16 text-center text-gray-500">Chargement des stocks…</div>

  return (
    <div className="max-w-7xl mx-auto px-4 py-8">
      <div className="flex flex-col sm:flex-row sm:items-end sm:justify-between gap-4 mb-6">
        <div>
          <h1 className="text-2xl font-extrabold text-gray-900">Gestion du stock</h1>
          <p className="text-sm text-gray-500 mt-1">Variantes alignées sur la base (<code className="text-xs bg-gray-100 px-1 rounded">product_variants.stock_quantity</code>)</p>
        </div>
        <button type="button" onClick={() => load()} className="btn-secondary self-start sm:self-auto">Rafraîchir</button>
      </div>

      <div className="flex flex-wrap items-center gap-3 mb-5">
        <div className="inline-flex rounded-xl border border-gray-200 p-0.5 bg-gray-50">
          <button type="button" onClick={() => setTab('low')}
            className={`px-4 py-2 text-sm font-semibold rounded-lg transition-colors ${tab === 'low' ? 'bg-white shadow-sm text-primary-700' : 'text-gray-600 hover:text-gray-900'}`}>
            Alertes & stock faible
          </button>
          <button type="button" onClick={() => setTab('all')}
            className={`px-4 py-2 text-sm font-semibold rounded-lg transition-colors ${tab === 'all' ? 'bg-white shadow-sm text-primary-700' : 'text-gray-600 hover:text-gray-900'}`}>
            Toutes les variantes
          </button>
        </div>
        <input
          type="search"
          placeholder="Filtrer par produit, SKU, couleur, taille…"
          value={search}
          onChange={e => setSearch(e.target.value)}
          className="flex-1 min-w-[200px] max-w-md px-3 py-2 border border-gray-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-primary-500"
        />
        <span className="text-sm text-gray-500">{shown.length} ligne{shown.length > 1 ? 's' : ''}</span>
      </div>

      {shown.length === 0 ? (
        <div className="rounded-2xl border border-emerald-100 bg-emerald-50/60 text-emerald-800 text-center py-14 px-6">
          {tab === 'low'
            ? 'Aucune alerte stock : toutes les variantes actives sont au-dessus du seuil.'
            : 'Aucune variante ne correspond au filtre.'}
        </div>
      ) : (
        <div className="card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full border-collapse text-sm">
              <thead className="bg-gray-50 border-b border-gray-100">
                <tr>
                  {['Produit', 'SKU', 'Déclinaison', 'Stock', 'Seuil', 'Mise à jour'].map(h => (
                    <th key={h} className="px-4 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wide">{h}</th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {shown.map((v: any) => (
                  <tr key={v.id} className="border-b border-gray-50 hover:bg-gray-50/40">
                    <td className="px-4 py-3 font-medium text-gray-900">{v.productName}</td>
                    <td className="px-4 py-3 font-mono text-gray-600">{v.sku}</td>
                    <td className="px-4 py-3 text-gray-600">
                      {[v.color, v.size].filter(Boolean).join(' · ') || '—'}
                    </td>
                    <td className="px-4 py-3">
                      <span className={`font-bold ${v.stockQuantity === 0 ? 'text-red-600' : v._lowFlag ? 'text-amber-600' : 'text-gray-800'}`}>
                        {v.stockQuantity}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-gray-500">{v.lowStockThreshold ?? 5}</td>
                    <td className="px-4 py-3">
                      <StockInput variantId={v.id} current={v.stockQuantity} onUpdate={updateStock} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  )
}

const StockInput = ({ variantId, current, onUpdate }: any) => {
  const [val, setVal] = useState(current)
  useEffect(() => { setVal(current) }, [current, variantId])

  const handleAdjust = (delta: number) => {
    const next = Math.max(0, val + delta)
    setVal(next)
  }

  return (
    <div className="flex items-center gap-2">
      <div className="flex items-center border border-gray-200 rounded-lg overflow-hidden bg-white">
        <button type="button" onClick={() => handleAdjust(-1)} className="px-2 py-1 bg-gray-50 hover:bg-gray-100 border-r border-gray-200">-</button>
        <input type="number" min={0} value={val} onChange={e => setVal(Number(e.target.value))}
          className="w-16 px-1 py-1.5 text-center text-sm outline-none" />
        <button type="button" onClick={() => handleAdjust(1)} className="px-2 py-1 bg-gray-50 hover:bg-gray-100 border-l border-gray-200">+</button>
      </div>
      <button type="button" onClick={() => onUpdate(variantId, val)} className="btn-primary text-xs py-1.5 px-3">OK</button>
    </div>
  )
}

/**
 * Ligne de stock par variante — utilisée dans le formulaire produit (mode édition).
 * Affiche le SKU, les attributs, le stock actuel, et permet la mise à jour rapide.
 */
const VariantStockRow = ({ variant, onUpdated }: { variant: any; onUpdated: () => void }) => {
  const [qty, setQty] = useState<number>(variant.stockQuantity ?? 0)
  const [saving, setSaving] = useState(false)

  useEffect(() => { setQty(variant.stockQuantity ?? 0) }, [variant.id, variant.stockQuantity])

  const applyStock = async () => {
    if (qty < 0) { toast.error('La quantité ne peut pas être négative'); return }
    setSaving(true)
    try {
      await api.patch(`/products/variants/${variant.id}/stock`, null, { params: { quantity: qty } })
      toast.success(`Stock mis à jour : ${qty} unité(s)`)
      onUpdated()
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur mise à jour stock')
    } finally {
      setSaving(false)
    }
  }

  const isLow  = qty > 0 && qty <= (variant.lowStockThreshold ?? 5)
  const isZero = qty === 0

  return (
    <div className="flex items-center gap-4 p-3 border border-gray-100 rounded-xl">
      <div className="min-w-0 flex-1">
        <p className="text-xs font-mono text-gray-500">{variant.sku}</p>
        <p className="text-sm font-medium text-gray-800">
          {[variant.color, variant.size, variant.material].filter(Boolean).join(' · ') || 'Variante principale'}
        </p>
      </div>
      <div className="flex items-center gap-2">
        {isZero && <span className="text-xs font-semibold text-red-600 bg-red-50 px-2 py-0.5 rounded-full">Rupture</span>}
        {isLow && !isZero && <span className="text-xs font-semibold text-amber-600 bg-amber-50 px-2 py-0.5 rounded-full">Stock faible</span>}
        <input
          type="number" min={0} value={qty}
          onChange={e => setQty(Number(e.target.value))}
          className="w-20 px-2 py-1.5 border border-gray-200 rounded-lg text-sm text-center"
        />
        <button
          type="button"
          onClick={applyStock}
          disabled={saving}
          className="btn-secondary text-xs py-1.5 px-3"
        >
          {saving ? '...' : 'Appliquer'}
        </button>
      </div>
    </div>
  )
}

// ---- CaissierChat ----

export const CaissierChat = () => {
  const [conversations, setConversations] = useState<any[]>([])
  const [selected, setSelected] = useState<any>(null)
  const [text, setText] = useState('')
  
  // Utilisation du hook WebSocket
  const { messages, setMessages, connected } = useChat(selected?.id)

  useEffect(() => {
    // Chargement initial des conversations
    const loadConversations = () => {
      api.get('/conversations').then(r => setConversations(r.data.data?.content || []))
    }
    loadConversations()
    // On garde un polling léger pour la LISTE des conversations (nouveaux clients)
    const interval = setInterval(loadConversations, 15_000)
    return () => clearInterval(interval)
  }, [])

  const selectConv = (c: any) => {
    setSelected(c)
    // Charger l'historique initial
    api.get(`/conversations/${c.id}/messages`)
       .then(r => setMessages([...(r.data.data?.content || [])].reverse()))
    // Marquer comme lu
    api.patch(`/conversations/${c.id}/read`)
  }

  const sendMessage = async () => {
    if (!text.trim() || !selected) return
    try {
      // L'envoi reste via REST (le backend diffusera via WebSocket ensuite)
      await api.post(`/conversations/${selected.id}/messages`, { content: text, messageType: 'TEXT' })
      setText('')
      // Pas besoin de recharger manuellement, le WebSocket poussera le message dans `messages`
    } catch (e: any) {
      toast.error(e.response?.data?.message || "Impossible d'envoyer le message")
    }
  }

  return (
    <div style={{ display: 'flex', height: 'calc(100vh - 64px)' }}>
      <div style={{ width: 300, borderRight: '1px solid #e5e7eb', background: '#fff', overflowY: 'auto' }}>
        <div style={{ padding: 16, fontWeight: 700, borderBottom: '1px solid #e5e7eb' }}>Conversations clients</div>
        {conversations.map(c => (
          <div key={c.id} onClick={() => selectConv(c)}
            style={{ padding: '12px 16px', cursor: 'pointer', background: selected?.id === c.id ? '#eff6ff' : 'transparent', borderBottom: '1px solid #f3f4f6' }}>
            <p style={{ fontWeight: 600 }}>
              {/* ✅ BUG 7 CORRIGÉ — customer.firstName/lastName au lieu de customerName */}
              {c.customer?.firstName} {c.customer?.lastName || 'Client'}
            </p>
            <p style={{ fontSize: 12, color: '#6b7280' }}>{c.subject || 'Support'} — {c.status}</p>
            {(c.unreadCount ?? 0) > 0 && <span style={{ background: '#ef4444', color: '#fff', borderRadius: 10, fontSize: 11, padding: '1px 7px' }}>{c.unreadCount}</span>}
          </div>
        ))}
      </div>
      <div style={{ flex: 1, display: 'flex', flexDirection: 'column' }}>
        {selected ? (
          <>
            <div style={{ flex: 1, overflowY: 'auto', padding: 20, display: 'flex', flexDirection: 'column', gap: 8 }}>
              {messages.map((m: any) => (
                <div key={m.id} style={{ alignSelf: m.sender?.role !== 'CLIENT' ? 'flex-end' : 'flex-start', background: m.sender?.role !== 'CLIENT' ? '#1a56db' : '#f3f4f6', color: m.sender?.role !== 'CLIENT' ? '#fff' : '#111', padding: '8px 14px', borderRadius: 12, maxWidth: '70%' }}>
                  {m.content}
                </div>
              ))}
            </div>
            <div style={{ padding: 16, borderTop: '1px solid #e5e7eb', display: 'flex', gap: 8 }}>
              <input value={text} onChange={e => setText(e.target.value)} onKeyDown={e => e.key === 'Enter' && sendMessage()}
                placeholder="Répondre..." style={{ flex: 1, padding: '10px 14px', borderRadius: 10, border: '1px solid #e5e7eb', fontSize: 14 }} />
              <button onClick={sendMessage} style={{ padding: '10px 20px', background: '#1a56db', color: '#fff', border: 'none', borderRadius: 10, cursor: 'pointer', fontWeight: 600 }}>Envoyer</button>
            </div>
          </>
        ) : (
          <div style={{ flex: 1, display: 'flex', alignItems: 'center', justifyContent: 'center', color: '#9ca3af' }}>Sélectionnez une conversation</div>
        )}
      </div>
    </div>
  )
}
