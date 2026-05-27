import { useEffect, useState } from 'react'
import { api } from '../../services/api'
import toast from 'react-hot-toast'

// ============================================================
// UsersPage — CRUD complet avec pagination et gestion d'erreurs
// ============================================================
export const UsersPage = () => {
  const [users, setUsers]           = useState<any[]>([])
  const [loading, setLoading]       = useState(true)
  const [error, setError]           = useState('')
  const [page, setPage]             = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [totalElements, setTotalElements] = useState(0)
  const [showCreate, setShowCreate] = useState(false)
  const [creating, setCreating]     = useState(false)
  const [createForm, setCreateForm] = useState({
    firstName: '', lastName: '', email: '', password: '', phone: '', role: 'CAISSIER',
  })

  const load = (p = 0) => {
    setLoading(true)
    setError('')
    api.get('/admin/users', { params: { page: p, size: 20 } })
      .then((r: any) => {
        setUsers(r.data.data?.content || [])
        setTotalPages(r.data.data?.totalPages || 0)
        setTotalElements(r.data.data?.totalElements || 0)
      })
      .catch(() => setError('Impossible de charger les utilisateurs'))
      .finally(() => setLoading(false))
  }

  useEffect(() => { load(page) }, [page])

  // ✅ BUG 1 CORRIGÉ — role envoyé en @RequestParam, pas dans le body
  const changeRole = async (userId: string, role: string) => {
    try {
      await api.patch(`/admin/users/${userId}/role`, null, { params: { role } })
      setUsers(u => u.map(x => x.id === userId ? { ...x, role } : x))
      toast.success('Rôle mis à jour : ' + role)
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur lors du changement de rôle')
    }
  }

  const toggleActive = async (userId: string, isActive: boolean) => {
    try {
      await api.patch(`/admin/users/${userId}/toggle-active`)
      setUsers(u => u.map(x => x.id === userId ? { ...x, isActive: !isActive } : x))
      toast.success(!isActive ? 'Compte activé' : 'Compte désactivé')
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur')
    }
  }

  const deleteUser = async (userId: string, name: string) => {
    if (!confirm(`Supprimer définitivement ${name} ?\nCette action est irréversible.`)) return
    try {
      await api.delete(`/admin/users/${userId}`)
      setUsers(u => u.filter(x => x.id !== userId))
      setTotalElements(t => t - 1)
      toast.success('Utilisateur supprimé')
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur suppression')
    }
  }

  const createUser = async (e: any) => {
    e.preventDefault()
    setCreating(true)
    try {
      await api.post('/admin/users', createForm)
      toast.success('Compte créé avec succès')
      setShowCreate(false)
      setCreateForm({ firstName: '', lastName: '', email: '', password: '', phone: '', role: 'CAISSIER' })
      load(0)
      setPage(0)
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur lors de la création')
    } finally {
      setCreating(false)
    }
  }

  if (loading) return <div style={{ padding: 60, textAlign: 'center', color: '#6b7280' }}>Chargement...</div>
  if (error)   return <div style={{ padding: 60, textAlign: 'center', color: '#ef4444' }}>{error}</div>

  return (
    <div style={{ padding: 32 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24 }}>
        <h1 style={{ fontSize: 24, fontWeight: 700 }}>Utilisateurs ({totalElements})</h1>
        <button
          onClick={() => setShowCreate(!showCreate)}
          style={{ padding: '10px 20px', background: '#1a56db', color: '#fff', border: 'none', borderRadius: 10, cursor: 'pointer', fontWeight: 600 }}
        >
          {showCreate ? 'Annuler' : '+ Nouveau compte'}
        </button>
      </div>

      {/* Formulaire de création */}
      {showCreate && (
        <form onSubmit={createUser} style={{ background: '#fff', borderRadius: 12, padding: 24, marginBottom: 24, boxShadow: '0 1px 4px rgba(0,0,0,.06)', display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 16 }}>
          {([
            ['Prénom *', 'firstName', 'text'],
            ['Nom *', 'lastName', 'text'],
            ['Email *', 'email', 'email'],
            ['Mot de passe *', 'password', 'password'],
            ['Téléphone', 'phone', 'text'],
          ] as const).map(([label, key, type]) => (
            <div key={key}>
              <label style={{ display: 'block', fontWeight: 600, marginBottom: 6, fontSize: 13 }}>{label}</label>
              <input
                type={type}
                required={key !== 'phone'}
                value={(createForm as any)[key]}
                onChange={e => setCreateForm(f => ({ ...f, [key]: e.target.value }))}
                style={{ width: '100%', padding: '9px 12px', border: '1px solid #e5e7eb', borderRadius: 8, fontSize: 14, boxSizing: 'border-box' }}
              />
            </div>
          ))}
          <div>
            <label style={{ display: 'block', fontWeight: 600, marginBottom: 6, fontSize: 13 }}>Rôle</label>
            <select
              value={createForm.role}
              onChange={e => setCreateForm(f => ({ ...f, role: e.target.value }))}
              style={{ width: '100%', padding: '9px 12px', border: '1px solid #e5e7eb', borderRadius: 8, fontSize: 14 }}
            >
              <option value="CLIENT">CLIENT</option>
              <option value="CAISSIER">CAISSIER</option>
              <option value="ADMIN">ADMIN</option>
            </select>
          </div>
          <div style={{ gridColumn: '1 / -1', display: 'flex', justifyContent: 'flex-end', gap: 12 }}>
            <button
              type="submit"
              disabled={creating}
              style={{ padding: '10px 28px', background: '#059669', color: '#fff', border: 'none', borderRadius: 8, fontWeight: 700, cursor: 'pointer', opacity: creating ? 0.6 : 1 }}
            >
              {creating ? 'Création...' : 'Créer le compte'}
            </button>
          </div>
        </form>
      )}

      {/* Table utilisateurs */}
      <div style={{ background: '#fff', borderRadius: 12, boxShadow: '0 1px 4px rgba(0,0,0,.06)', overflow: 'hidden' }}>
        <table style={{ width: '100%', borderCollapse: 'collapse' }}>
          <thead>
            <tr style={{ background: '#f9fafb', borderBottom: '1px solid #e5e7eb' }}>
              {['Nom', 'Email', 'Téléphone', 'Rôle', 'Statut', 'Actions'].map(h => (
                <th key={h} style={{ padding: '12px 16px', textAlign: 'left', fontSize: 12, fontWeight: 600, color: '#6b7280', textTransform: 'uppercase' }}>{h}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {users.map(u => (
              <tr key={u.id} style={{ borderBottom: '1px solid #f3f4f6' }}>
                <td style={{ padding: '12px 16px', fontWeight: 500 }}>{u.firstName} {u.lastName}</td>
                <td style={{ padding: '12px 16px', color: '#6b7280', fontSize: 13 }}>{u.email}</td>
                <td style={{ padding: '12px 16px', color: '#9ca3af', fontSize: 13 }}>{u.phone || '—'}</td>
                <td style={{ padding: '12px 16px' }}>
                  <select
                    value={u.role}
                    onChange={e => changeRole(u.id, e.target.value)}
                    style={{ padding: '4px 8px', border: '1px solid #e5e7eb', borderRadius: 6, fontSize: 13, background: '#fff' }}
                  >
                    <option value="CLIENT">CLIENT</option>
                    <option value="CAISSIER">CAISSIER</option>
                    <option value="ADMIN">ADMIN</option>
                  </select>
                </td>
                <td style={{ padding: '12px 16px' }}>
                  <span style={{ padding: '3px 10px', borderRadius: 20, fontSize: 12, fontWeight: 600, background: u.isActive ? '#dcfce7' : '#fee2e2', color: u.isActive ? '#059669' : '#ef4444' }}>
                    {u.isActive ? 'Actif' : 'Inactif'}
                  </span>
                </td>
                <td style={{ padding: '12px 16px' }}>
                  <div style={{ display: 'flex', gap: 8 }}>
                    <button
                      onClick={() => toggleActive(u.id, u.isActive)}
                      style={{ padding: '4px 12px', background: '#f3f4f6', border: 'none', borderRadius: 6, cursor: 'pointer', fontSize: 13 }}
                    >
                      {u.isActive ? 'Désactiver' : 'Activer'}
                    </button>
                    <button
                      onClick={() => deleteUser(u.id, `${u.firstName} ${u.lastName}`)}
                      style={{ padding: '4px 12px', background: '#fee2e2', color: '#ef4444', border: 'none', borderRadius: 6, cursor: 'pointer', fontSize: 13 }}
                    >
                      Supprimer
                    </button>
                  </div>
                </td>
              </tr>
            ))}
            {users.length === 0 && (
              <tr><td colSpan={6} style={{ padding: 32, textAlign: 'center', color: '#9ca3af' }}>Aucun utilisateur trouvé</td></tr>
            )}
          </tbody>
        </table>
      </div>

      {/* Pagination */}
      {totalPages > 1 && (
        <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', gap: 12, marginTop: 20 }}>
          <button
            disabled={page === 0}
            onClick={() => setPage(p => p - 1)}
            style={{ padding: '8px 16px', border: '1px solid #e5e7eb', borderRadius: 8, cursor: page === 0 ? 'not-allowed' : 'pointer', opacity: page === 0 ? 0.4 : 1, background: '#fff' }}
          >
            ← Précédent
          </button>
          <span style={{ color: '#6b7280', fontSize: 14 }}>Page {page + 1} / {totalPages}</span>
          <button
            disabled={page >= totalPages - 1}
            onClick={() => setPage(p => p + 1)}
            style={{ padding: '8px 16px', border: '1px solid #e5e7eb', borderRadius: 8, cursor: page >= totalPages - 1 ? 'not-allowed' : 'pointer', opacity: page >= totalPages - 1 ? 0.4 : 1, background: '#fff' }}
          >
            Suivant →
          </button>
        </div>
      )}
    </div>
  )
}

// ============================================================
// CouponsPage — BUG 12 : types numériques + toggle + suppression
// ============================================================
export const CouponsPage = () => {
  const [coupons, setCoupons] = useState<any[]>([])
  const [loading, setLoading] = useState(true)
  const [showForm, setShowForm] = useState(false)
  const [form, setForm] = useState({
    code: '', discountType: 'PERCENT', discountValue: '', minOrderAmount: '', usageLimit: '',
  })

  const load = () => {
    setLoading(true)
    api.get('/coupons')
      .then((r: any) => setCoupons(r.data.data || []))
      .catch(() => toast.error('Impossible de charger les coupons'))
      .finally(() => setLoading(false))
  }

  useEffect(() => { load() }, [])

  // ✅ BUG 12 CORRIGÉ — conversion des valeurs en nombres avant envoi
  const createCoupon = async (e: any) => {
    e.preventDefault()
    try {
      await api.post('/coupons', {
        code:            form.code.trim().toUpperCase(),
        discountType:    form.discountType,
        discountValue:   Number(form.discountValue),
        minOrderAmount:  form.minOrderAmount ? Number(form.minOrderAmount) : undefined,
        usageLimit:      form.usageLimit     ? Number(form.usageLimit)     : undefined,
      })
      toast.success('Coupon créé avec succès')
      setShowForm(false)
      setForm({ code: '', discountType: 'PERCENT', discountValue: '', minOrderAmount: '', usageLimit: '' })
      load()
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur lors de la création')
    }
  }

  const toggleCoupon = async (id: string, isActive: boolean) => {
    try {
      await api.patch(`/coupons/${id}/toggle`)
      setCoupons(c => c.map(x => x.id === id ? { ...x, isActive: !isActive } : x))
      toast.success(isActive ? 'Coupon désactivé' : 'Coupon activé')
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur')
    }
  }

  const deleteCoupon = async (id: string, code: string) => {
    if (!confirm(`Supprimer le coupon "${code}" ?\nCette action est irréversible.`)) return
    try {
      await api.delete(`/coupons/${id}`)
      setCoupons(c => c.filter(x => x.id !== id))
      toast.success('Coupon supprimé')
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur suppression')
    }
  }

  if (loading) return <div style={{ padding: 60, textAlign: 'center', color: '#6b7280' }}>Chargement...</div>

  return (
    <div style={{ padding: 32 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24 }}>
        <h1 style={{ fontSize: 24, fontWeight: 700 }}>Codes promo ({coupons.length})</h1>
        <button
          onClick={() => setShowForm(!showForm)}
          style={{ padding: '10px 20px', background: '#1a56db', color: '#fff', border: 'none', borderRadius: 10, cursor: 'pointer', fontWeight: 600 }}
        >
          {showForm ? 'Annuler' : '+ Nouveau coupon'}
        </button>
      </div>

      {showForm && (
        <form onSubmit={createCoupon} style={{ background: '#fff', borderRadius: 12, padding: 24, marginBottom: 24, boxShadow: '0 1px 4px rgba(0,0,0,.06)', display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 16 }}>
          {([['Code *', 'code'], ['Valeur *', 'discountValue'], ['Commande min (MGA)', 'minOrderAmount'], ['Limite utilisation', 'usageLimit']] as const).map(([label, key]) => (
            <div key={key}>
              <label style={{ display: 'block', fontWeight: 600, marginBottom: 6, fontSize: 13 }}>{label}</label>
              <input
                value={(form as any)[key]}
                required={key === 'code' || key === 'discountValue'}
                onChange={e => setForm(f => ({ ...f, [key]: e.target.value }))}
                style={{ width: '100%', padding: '9px 12px', border: '1px solid #e5e7eb', borderRadius: 8, fontSize: 14, boxSizing: 'border-box' }}
              />
            </div>
          ))}
          <div>
            <label style={{ display: 'block', fontWeight: 600, marginBottom: 6, fontSize: 13 }}>Type de réduction</label>
            <select
              value={form.discountType}
              onChange={e => setForm(f => ({ ...f, discountType: e.target.value }))}
              style={{ width: '100%', padding: '9px 12px', border: '1px solid #e5e7eb', borderRadius: 8, fontSize: 14 }}
            >
              <option value="PERCENT">Pourcentage (%)</option>
              <option value="FIXED">Montant fixe (MGA)</option>
            </select>
          </div>
          <div style={{ display: 'flex', alignItems: 'flex-end' }}>
            <button type="submit" style={{ width: '100%', padding: '10px 0', background: '#059669', color: '#fff', border: 'none', borderRadius: 8, fontWeight: 700, cursor: 'pointer' }}>
              Créer le coupon
            </button>
          </div>
        </form>
      )}

      <div style={{ display: 'grid', gap: 12 }}>
        {coupons.length === 0 ? (
          <div style={{ background: '#f9fafb', borderRadius: 12, padding: 32, textAlign: 'center', color: '#9ca3af' }}>
            Aucun coupon créé — cliquez sur "+ Nouveau coupon" pour commencer.
          </div>
        ) : coupons.map(c => (
          <div key={c.id} style={{ background: '#fff', borderRadius: 12, padding: '16px 20px', boxShadow: '0 1px 4px rgba(0,0,0,.06)', display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
            <div>
              <span style={{ fontFamily: 'monospace', fontWeight: 700, fontSize: 16, color: '#1a56db' }}>{c.code}</span>
              <span style={{ marginLeft: 16, color: '#6b7280', fontSize: 14 }}>
                {c.discountValue}{c.discountType === 'PERCENT' ? '%' : ' MGA'} de réduction
              </span>
              {c.minOrderAmount > 0 && (
                <span style={{ marginLeft: 8, color: '#9ca3af', fontSize: 13 }}>min {c.minOrderAmount?.toLocaleString()} MGA</span>
              )}
            </div>
            <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
              <span style={{ fontSize: 13, color: '#6b7280' }}>
                {c.usageCount ?? 0}/{c.usageLimit ?? '∞'} utilisations
              </span>
              <span style={{ padding: '3px 10px', borderRadius: 20, fontSize: 12, fontWeight: 600, background: c.isActive ? '#dcfce7' : '#fee2e2', color: c.isActive ? '#059669' : '#ef4444' }}>
                {c.isActive ? 'Actif' : 'Inactif'}
              </span>
              <button
                onClick={() => toggleCoupon(c.id, c.isActive)}
                style={{ padding: '4px 12px', background: '#f3f4f6', border: 'none', borderRadius: 6, cursor: 'pointer', fontSize: 13 }}
              >
                {c.isActive ? 'Désactiver' : 'Activer'}
              </button>
              <button
                onClick={() => deleteCoupon(c.id, c.code)}
                style={{ padding: '4px 12px', background: '#fee2e2', color: '#ef4444', border: 'none', borderRadius: 6, cursor: 'pointer', fontSize: 13 }}
              >
                Supprimer
              </button>
            </div>
          </div>
        ))}
      </div>
    </div>
  )
}

// ============================================================
// ReviewsModerationPage
// ============================================================
export const ReviewsModerationPage = () => {
  const [reviews, setReviews] = useState<any[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    api.get('/reviews/pending')
      .then((r: any) => setReviews(r.data.data?.content || []))
      .catch(() => toast.error('Impossible de charger les avis'))
      .finally(() => setLoading(false))
  }, [])

  const approve = async (id: string) => {
    try {
      await api.patch(`/reviews/${id}/approve`)
      setReviews(r => r.filter((x: any) => x.id !== id))
      toast.success('Avis approuvé')
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur')
    }
  }

  const reject = async (id: string) => {
    try {
      await api.delete(`/reviews/${id}`)
      setReviews(r => r.filter((x: any) => x.id !== id))
      toast.success('Avis rejeté et supprimé')
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur')
    }
  }

  if (loading) return <div style={{ padding: 60, textAlign: 'center', color: '#6b7280' }}>Chargement...</div>

  return (
    <div style={{ padding: 32 }}>
      <h1 style={{ fontSize: 24, fontWeight: 700, marginBottom: 24 }}>Modération des avis</h1>
      {reviews.length === 0 ? (
        <div style={{ background: '#f0fdf4', borderRadius: 12, padding: 32, textAlign: 'center', color: '#059669', fontWeight: 600 }}>
          ✓ Aucun avis en attente de modération
        </div>
      ) : (
        <div style={{ display: 'grid', gap: 12 }}>
          {reviews.map((r: any) => (
            <div key={r.id} style={{ background: '#fff', borderRadius: 12, padding: 20, boxShadow: '0 1px 4px rgba(0,0,0,.06)' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 12 }}>
                <div>
                  <span style={{ fontWeight: 700 }}>{r.authorName}</span>
                  <span style={{ marginLeft: 12, color: '#f59e0b', fontSize: 16 }}>
                    {'★'.repeat(r.rating)}{'☆'.repeat(5 - r.rating)}
                  </span>
                  {r.isVerified && <span style={{ marginLeft: 8, fontSize: 11, color: '#059669', background: '#f0fdf4', padding: '2px 6px', borderRadius: 10 }}>✓ Achat vérifié</span>}
                </div>
                <span style={{ color: '#9ca3af', fontSize: 13 }}>{r.productName || `Produit ID: ${r.productId}`}</span>
              </div>
              {r.title && <p style={{ fontWeight: 600, marginBottom: 4 }}>{r.title}</p>}
              <p style={{ color: '#6b7280', marginBottom: 16 }}>{r.body}</p>
              <div style={{ display: 'flex', gap: 8 }}>
                <button
                  onClick={() => approve(r.id)}
                  style={{ padding: '7px 18px', background: '#059669', color: '#fff', border: 'none', borderRadius: 8, cursor: 'pointer', fontWeight: 600 }}
                >
                  Approuver
                </button>
                <button
                  onClick={() => reject(r.id)}
                  style={{ padding: '7px 18px', background: '#ef4444', color: '#fff', border: 'none', borderRadius: 8, cursor: 'pointer', fontWeight: 600 }}
                >
                  Rejeter
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}