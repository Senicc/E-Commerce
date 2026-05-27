import { useEffect, useState } from 'react'
import { api } from '../../services/api'
import toast from 'react-hot-toast'
import { FolderTree, Trash2, Edit3, Plus } from 'lucide-react'

export const CategoriesPage = () => {
  const [categories, setCategories] = useState<any[]>([])
  const [loading, setLoading] = useState(true)
  const [showForm, setShowForm] = useState(false)
  const [form, setForm] = useState({ id: '', name: '', slug: '', description: '', parentId: '' })

  const load = () => {
    setLoading(true)
    api.get('/categories')
      .then((r: any) => setCategories(r.data.data || []))
      .catch(() => toast.error('Impossible de charger les catégories'))
      .finally(() => setLoading(false))
  }

  useEffect(() => { load() }, [])

  const handleSubmit = async (e: any) => {
    e.preventDefault()
    try {
      const payload = {
        name: form.name,
        description: form.description,
        parentId: form.parentId || null
      }
      if (form.id) {
        await api.put(`/categories/${form.id}`, payload)
        toast.success('Catégorie mise à jour')
      } else {
        await api.post('/categories', payload)
        toast.success('Catégorie créée')
      }
      setForm({ id: '', name: '', slug: '', description: '', parentId: '' })
      setShowForm(false)
      load()
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur lors de l\'enregistrement')
    }
  }

  const deleteCat = async (cat: any) => {
    if (!confirm(`Désactiver la catégorie "${cat.name}" ?`)) return
    try {
      await api.delete(`/categories/${cat.id}`)
      toast.success('Catégorie désactivée')
      load()
    } catch (e: any) {
      toast.error('Erreur')
    }
  }

  const openForm = (cat?: any) => {
    if (cat) setForm({ ...cat, parentId: cat.parentId || '' })
    else setForm({ id: '', name: '', slug: '', description: '', parentId: '' })
    setShowForm(true)
  }

  // Flatten the tree for rendering options
  const flatCategories: any[] = []
  const flatten = (list: any[], prefix = '') => {
    list.forEach(c => {
      flatCategories.push({ ...c, displayName: `${prefix}${c.name}` })
      if (c.children && c.children.length > 0) flatten(c.children, prefix + '— ')
    })
  }
  flatten(categories)

  if (loading) return <div style={{ padding: 60, textAlign: 'center' }}>Chargement...</div>

  return (
    <div style={{ padding: 32 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24 }}>
        <h1 style={{ fontSize: 24, fontWeight: 700, display: 'flex', alignItems: 'center', gap: 8 }}>
          <FolderTree /> Catégories
        </h1>
        <button onClick={() => openForm()} style={{ padding: '10px 20px', background: '#1a56db', color: '#fff', border: 'none', borderRadius: 10, cursor: 'pointer', fontWeight: 600 }}>
          + Nouvelle
        </button>
      </div>

      {showForm && (
        <form onSubmit={handleSubmit} style={{ background: '#fff', padding: 24, borderRadius: 12, marginBottom: 24, boxShadow: '0 1px 4px rgba(0,0,0,.06)' }}>
          <h2 style={{ marginBottom: 16, fontWeight: 600, fontSize: 18 }}>{form.id ? 'Modifier' : 'Créer'} une catégorie</h2>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 16, marginBottom: 16 }}>
            <div>
              <label style={{ display: 'block', fontSize: 12, fontWeight: 600, marginBottom: 6 }}>Nom *</label>
              <input value={form.name} onChange={e => setForm({ ...form, name: e.target.value })} required style={{ width: '100%', padding: '8px 12px', borderRadius: 8, border: '1px solid #e5e7eb' }} />
            </div>
            <div>
              <label style={{ display: 'block', fontSize: 12, fontWeight: 600, marginBottom: 6 }}>Catégorie Parente</label>
              <select value={form.parentId} onChange={e => setForm({ ...form, parentId: e.target.value })} style={{ width: '100%', padding: '8px 12px', borderRadius: 8, border: '1px solid #e5e7eb' }}>
                <option value="">-- Aucune (Racine) --</option>
                {flatCategories.filter(c => c.id !== form.id).map(c => (
                  <option key={c.id} value={c.id}>{c.displayName}</option>
                ))}
              </select>
            </div>
            <div style={{ gridColumn: '1 / -1' }}>
              <label style={{ display: 'block', fontSize: 12, fontWeight: 600, marginBottom: 6 }}>Description</label>
              <textarea value={form.description || ''} onChange={e => setForm({ ...form, description: e.target.value })} style={{ width: '100%', padding: '8px 12px', borderRadius: 8, border: '1px solid #e5e7eb' }} rows={3} />
            </div>
          </div>
          <div style={{ display: 'flex', gap: 12, justifyContent: 'flex-end' }}>
            <button type="button" onClick={() => setShowForm(false)} style={{ padding: '8px 16px', background: '#f3f4f6', border: 'none', borderRadius: 8, cursor: 'pointer' }}>Annuler</button>
            <button type="submit" style={{ padding: '8px 16px', background: '#059669', color: '#fff', border: 'none', borderRadius: 8, cursor: 'pointer', fontWeight: 600 }}>Enregistrer</button>
          </div>
        </form>
      )}

      <div style={{ background: '#fff', borderRadius: 12, overflow: 'hidden', boxShadow: '0 1px 4px rgba(0,0,0,.06)' }}>
        <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
          <thead>
            <tr style={{ background: '#f9fafb', fontSize: 12, textTransform: 'uppercase', color: '#6b7280' }}>
              <th style={{ padding: '12px 16px' }}>Nom</th>
              <th style={{ padding: '12px 16px' }}>Slug</th>
              <th style={{ padding: '12px 16px' }}>Statut</th>
              <th style={{ padding: '12px 16px', textAlign: 'right' }}>Actions</th>
            </tr>
          </thead>
          <tbody>
            {flatCategories.map(c => (
              <tr key={c.id} style={{ borderBottom: '1px solid #f3f4f6' }}>
                <td style={{ padding: '12px 16px', fontWeight: 500 }}>
                  <span style={{ color: '#9ca3af', marginRight: 8 }}>{c.displayName.replace(c.name, '')}</span>
                  {c.name}
                </td>
                <td style={{ padding: '12px 16px', color: '#6b7280', fontSize: 13 }}>{c.slug}</td>
                <td style={{ padding: '12px 16px' }}>
                  <span style={{ fontSize: 11, padding: '2px 8px', borderRadius: 12, background: c.isActive ? '#dcfce7' : '#fee2e2', color: c.isActive ? '#059669' : '#ef4444' }}>
                    {c.isActive ? 'Actif' : 'Désactivé'}
                  </span>
                </td>
                <td style={{ padding: '12px 16px', textAlign: 'right' }}>
                  <button onClick={() => openForm(c)} style={{ border: 'none', background: 'none', cursor: 'pointer', color: '#3b82f6', marginRight: 12 }}><Edit3 size={18} /></button>
                  <button onClick={() => deleteCat(c)} style={{ border: 'none', background: 'none', cursor: 'pointer', color: '#ef4444' }}><Trash2 size={18} /></button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        {flatCategories.length === 0 && <div style={{ padding: 32, textAlign: 'center', color: '#9ca3af' }}>Aucune catégorie.</div>}
      </div>
    </div>
  )
}
