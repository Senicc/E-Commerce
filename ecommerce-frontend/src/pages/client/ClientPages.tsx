import React, { useEffect, useState } from 'react'
import { useChat } from '../../hooks/useChat'

import { Link, useNavigate, useParams } from 'react-router-dom'
import { api } from '../../services/api'
import toast from 'react-hot-toast'

// ---- CheckoutPage ---- BUG 3 CORRIGÉ : sélection d'adresse & coupon
export const CheckoutPage = () => {
  const navigate = useNavigate()
  const [cart, setCart]             = useState<any>(null)
  const [addresses, setAddresses]   = useState<any[]>([])
  const [selectedAddr, setAddr]     = useState('')
  const [couponCode, setCoupon]     = useState('')
  const [loading, setLoading]       = useState(true)
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    Promise.all([
      api.get('/cart').then(r => setCart(r.data.data)),
      api.get('/users/me/addresses').then(r => {
        const addrs = r.data.data || []
        setAddresses(addrs)
        // présélectionner l'adresse par défaut si elle existe
        const def = addrs.find((a: any) => a.isDefault)
        if (def) setAddr(def.id)
      }),
    ]).finally(() => setLoading(false))
  }, [])

  const [paymentMethod, setMethod] = useState<'STRIPE' | 'CASH'>('STRIPE')

  const handleOrder = async () => {
    if (!selectedAddr && addresses.length > 0) {
      toast.error('Veuillez sélectionner une adresse de livraison')
      return
    }
    setSubmitting(true)
    try {
      const r = await api.post('/orders', {
        addressId:  selectedAddr || null,
        couponCode: couponCode.trim() || undefined,
        items: cart?.items?.map((i: any) => ({ variantId: i.variantId, quantity: i.quantity }))
      })
      const order = r.data.data

      if (paymentMethod === 'STRIPE') {
        // En mode démo, on redirige vers le détail pour simuler le paiement
        navigate(`/orders/${order.id}`)
        toast.success('Commande créée. Veuillez procéder au paiement.')
      } else {
        navigate(`/orders/${order.id}/confirmation`)
      }
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur lors de la commande')
    } finally {
      setSubmitting(false)
    }
  }

  const fmt = (n: number) =>
    new Intl.NumberFormat('fr-MG', { style: 'currency', currency: 'MGA', minimumFractionDigits: 0 }).format(n)

  if (loading) return <div style={{ padding: 60, textAlign: 'center' }}>Chargement...</div>

  return (
    <div style={{ maxWidth: 700, margin: '40px auto', padding: '0 20px' }}>
      <h1 style={{ fontSize: 24, fontWeight: 700, marginBottom: 24 }}>Finaliser la commande</h1>

      {/* Sélection d'adresse */}
      {addresses.length > 0 ? (
        <div style={{ background: '#fff', borderRadius: 12, padding: 20, marginBottom: 16, boxShadow: '0 1px 4px rgba(0,0,0,.06)' }}>
          <h2 style={{ fontWeight: 600, marginBottom: 12 }}>Adresse de livraison</h2>
          {addresses.map((a: any) => (
            <label key={a.id} style={{ display: 'flex', alignItems: 'flex-start', gap: 10, marginBottom: 10, cursor: 'pointer' }}>
              <input type="radio" name="address" value={a.id} checked={selectedAddr === a.id} onChange={() => setAddr(a.id)} style={{ marginTop: 3 }} />
              <span style={{ fontSize: 14, color: '#374151' }}>
                <strong>{a.fullName}</strong> — {a.street}, {a.city}
                {a.isDefault && <span style={{ marginLeft: 8, fontSize: 11, color: '#1a56db', background: '#eff6ff', padding: '2px 6px', borderRadius: 10 }}>Par défaut</span>}
              </span>
            </label>
          ))}
        </div>
      ) : (
        <div style={{ background: '#fffbeb', borderRadius: 12, padding: 16, marginBottom: 16, border: '1px solid #fde68a', fontSize: 14, color: '#92400e' }}>
          ⚠ Aucune adresse enregistrée. <Link to="/profile" style={{ color: '#1a56db' }}>Ajouter une adresse</Link> dans votre profil.
        </div>
      )}

      {/* Code promo */}
      <div style={{ background: '#fff', borderRadius: 12, padding: 20, marginBottom: 16, boxShadow: '0 1px 4px rgba(0,0,0,.06)' }}>
        <h2 style={{ fontWeight: 600, marginBottom: 12 }}>Code promo (optionnel)</h2>
        <input
          value={couponCode}
          onChange={e => setCoupon(e.target.value.toUpperCase())}
          placeholder="Ex : PROMO10"
          style={{ width: '100%', padding: '10px 14px', border: '1px solid #e5e7eb', borderRadius: 8, fontSize: 14, boxSizing: 'border-box' }}
        />
      </div>

      {/* Méthode de paiement */}
      <div style={{ background: '#fff', borderRadius: 12, padding: 20, marginBottom: 16, boxShadow: '0 1px 4px rgba(0,0,0,.06)' }}>
        <h2 style={{ fontWeight: 600, marginBottom: 12 }}>Méthode de paiement</h2>
        <div style={{ display: 'flex', gap: 12 }}>
          <button
            onClick={() => setMethod('STRIPE')}
            style={{ flex: 1, padding: 12, border: paymentMethod === 'STRIPE' ? '2px solid #1a56db' : '1px solid #e5e7eb', borderRadius: 10, background: paymentMethod === 'STRIPE' ? '#eff6ff' : '#fff', cursor: 'pointer', textAlign: 'center' }}>
            <span style={{ display: 'block', fontSize: 16, fontWeight: 700, color: paymentMethod === 'STRIPE' ? '#1e40af' : '#374151' }}>💳 Carte / Mobile</span>
            <span style={{ fontSize: 11, color: '#6b7280' }}>Paiement sécurisé</span>
          </button>
          <button
            onClick={() => setMethod('CASH')}
            style={{ flex: 1, padding: 12, border: paymentMethod === 'CASH' ? '2px solid #1a56db' : '1px solid #e5e7eb', borderRadius: 10, background: paymentMethod === 'CASH' ? '#eff6ff' : '#fff', cursor: 'pointer', textAlign: 'center' }}>
            <span style={{ display: 'block', fontSize: 16, fontWeight: 700, color: paymentMethod === 'CASH' ? '#1e40af' : '#374151' }}>💵 Espèces</span>
            <span style={{ fontSize: 11, color: '#6b7280' }}>À la livraison</span>
          </button>
        </div>
      </div>

      {/* Récapitulatif */}
      {cart?.items?.map((item: any) => (
        <div key={item.cartItemId} style={{ display: 'flex', justifyContent: 'space-between', padding: '12px 0', borderBottom: '1px solid #e5e7eb' }}>
          <span style={{ fontSize: 14 }}>{item.productName} × {item.quantity}</span>
          <span style={{ fontWeight: 600 }}>{fmt(item.lineTotal)}</span>
        </div>
      ))}
      <div style={{ display: 'flex', justifyContent: 'space-between', padding: '16px 0', fontWeight: 700, fontSize: 18 }}>
        <span>Total</span>
        <span style={{ color: '#1a56db' }}>{fmt(cart?.subtotal || 0)}</span>
      </div>

      <button
        onClick={handleOrder}
        disabled={submitting}
        style={{ width: '100%', padding: 14, background: submitting ? '#9ca3af' : '#1a56db', color: '#fff', border: 'none', borderRadius: 12, fontSize: 16, fontWeight: 700, cursor: submitting ? 'not-allowed' : 'pointer', marginTop: 8 }}
      >
        {submitting ? 'Traitement en cours...' : paymentMethod === 'STRIPE' ? 'Payer maintenant' : 'Confirmer la commande'}
      </button>
    </div>
  )
}

// ---- OrderDetailPage ----
export const OrderDetailPage = () => {
  const { id } = useParams()
  const [order, setOrder] = useState<any>(null)
  const [paying, setPaying] = useState(false)

  const loadOrder = () => api.get(`/orders/${id}`).then(r => setOrder(r.data.data))

  useEffect(() => { loadOrder() }, [id])

  const simulatePayment = async () => {
    setPaying(true)
    try {
      await api.post(`/payments/simulate/${id}`)
      toast.success('Paiement simulé avec succès !')
      loadOrder()
    } catch (e: any) {
      toast.error('Erreur simulation paiement')
    } finally {
      setPaying(false)
    }
  }

  if (!order) return <div style={{ padding: 60, textAlign: 'center' }}>Chargement...</div>

  const statusColor: Record<string, string> = {
    PENDING: '#f59e0b', CONFIRMED: '#3b82f6', PROCESSING: '#8b5cf6',
    SHIPPED: '#06b6d4', DELIVERED: '#059669', CANCELLED: '#ef4444', REFUNDED: '#6b7280'
  }

  const isPaid = order.lastPayment?.status === 'COMPLETED'

  return (
    <div style={{ maxWidth: 700, margin: '40px auto', padding: '0 20px' }}>
      <Link to="/orders" style={{ color: '#6b7280', textDecoration: 'none', fontSize: 14 }}>← Retour aux commandes</Link>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 16 }}>
        <h1 style={{ fontSize: 24, fontWeight: 700 }}>{order.orderNumber}</h1>
        <span style={{ padding: '4px 12px', borderRadius: 20, fontSize: 13, fontWeight: 600, background: statusColor[order.status] + '22', color: statusColor[order.status] }}>{order.status}</span>
      </div>

      <div style={{ background: '#fff', borderRadius: 16, padding: 24, marginTop: 24, boxShadow: '0 1px 3px rgba(0,0,0,.1)' }}>
        <h2 style={{ fontSize: 16, fontWeight: 700, marginBottom: 16 }}>Articles</h2>
        {order.items?.map((item: any) => (
          <div key={item.id} style={{ display: 'flex', justifyContent: 'space-between', padding: '10px 0', borderBottom: '1px solid #f3f4f6' }}>
            <span style={{ fontSize: 14 }}>{item.productName} × {item.quantity}</span>
            <span style={{ fontWeight: 600, fontSize: 14 }}>{item.totalPrice?.toLocaleString()} MGA</span>
          </div>
        ))}
        <div style={{ display: 'flex', justifyContent: 'space-between', padding: '16px 0', fontWeight: 700, fontSize: 18 }}>
          <span>Total</span>
          <span style={{ color: '#1a56db' }}>{order.totalAmount?.toLocaleString()} MGA</span>
        </div>
      </div>

      {/* État du paiement */}
      <div style={{ background: isPaid ? '#ecfdf5' : '#fff7ed', borderRadius: 16, padding: 24, marginTop: 16, border: isPaid ? '1px solid #10b98133' : '1px solid #f59e0b33' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <div>
            <h2 style={{ fontSize: 16, fontWeight: 700, color: isPaid ? '#065f46' : '#9a3412' }}>
              {isPaid ? '✓ Paiement confirmé' : '⚠ Paiement en attente'}
            </h2>
            <p style={{ fontSize: 13, color: isPaid ? '#047857' : '#c2410c', marginTop: 4 }}>
              {isPaid ? `Payé le ${new Date(order.lastPayment.paidAt).toLocaleDateString()}` : 'Votre commande est réservée, mais le paiement n\'est pas encore validé.'}
            </p>
          </div>
          {!isPaid && order.status === 'PENDING' && (
            <button
              onClick={simulatePayment}
              disabled={paying}
              style={{ padding: '10px 20px', background: '#1a56db', color: '#fff', border: 'none', borderRadius: 10, fontWeight: 600, cursor: 'pointer' }}>
              {paying ? 'Traitement...' : 'Payer (Simulation)'}
            </button>
          )}
        </div>
      </div>
    </div>
  )
}

// ---- OrderConfirmation ----
export const OrderConfirmation = () => {
  const { id } = useParams()
  return (
    <div style={{ maxWidth: 500, margin: '80px auto', padding: '0 20px', textAlign: 'center' }}>
      <div style={{ fontSize: 64, marginBottom: 16 }}>🎉</div>
      <h1 style={{ fontSize: 28, fontWeight: 700, color: '#059669', marginBottom: 12 }}>Commande confirmée !</h1>
      <p style={{ color: '#6b7280', marginBottom: 32 }}>Votre commande a été passée avec succès. Vous pouvez suivre son statut dans votre espace commandes.</p>
      <div style={{ display: 'flex', gap: 12, justifyContent: 'center' }}>
        <Link to={`/orders/${id}`} style={{ padding: '12px 24px', background: '#1a56db', color: '#fff', borderRadius: 10, textDecoration: 'none', fontWeight: 600 }}>Voir la commande</Link>
        <Link to="/" style={{ padding: '12px 24px', background: '#f3f4f6', color: '#374151', borderRadius: 10, textDecoration: 'none', fontWeight: 600 }}>Continuer les achats</Link>
      </div>
    </div>
  )
}

// ---- ProfilePage ---- BUG 14 (améliorations) : Edition profil et mot de passe
export const ProfilePage = () => {
  const [profile, setProfile] = useState<any>(null)
  const [isEditing, setIsEditing] = useState(false)
  const [form, setForm] = useState({ firstName: '', lastName: '', phone: '' })
  const [isChangingPwd, setIsChangingPwd] = useState(false)
  const [pwdForm, setPwdForm] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' })
  const [loading, setLoading] = useState(false)

  const [addresses, setAddresses] = useState<any[]>([])
  const [isAddingAddress, setIsAddingAddress] = useState(false)
  const [addrForm, setAddrForm] = useState({ fullName: '', phone: '', street: '', city: '', postalCode: '', country: 'Madagascar' })

  const loadProfile = () => {
    api.get('/users/me').then(r => {
      setProfile(r.data.data)
      setForm({
        firstName: r.data.data.firstName || '',
        lastName:  r.data.data.lastName || '',
        phone:     r.data.data.phone || ''
      })
    })
    api.get('/users/me/addresses').then(r => {
      setAddresses(r.data.data || [])
    })
  }

  useEffect(() => { loadProfile() }, [])

  const updateProfile = async (e: any) => {
    e.preventDefault()
    setLoading(true)
    try {
      await api.patch('/users/me', form)
      toast.success('Profil mis à jour')
      setIsEditing(false)
      loadProfile()
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur de mise à jour')
    } finally {
      setLoading(false)
    }
  }

  const changePassword = async (e: any) => {
    e.preventDefault()
    setLoading(true)
    try {
      await api.patch('/users/me/password', pwdForm)
      toast.success('Mot de passe changé avec succès')
      setIsChangingPwd(false)
      setPwdForm({ currentPassword: '', newPassword: '', confirmPassword: '' })
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur changement mot de passe')
    } finally {
      setLoading(false)
    }
  }

  const addAddress = async (e: any) => {
    e.preventDefault()
    setLoading(true)
    try {
      await api.post('/users/me/addresses', addrForm)
      toast.success('Adresse ajoutée avec succès')
      setIsAddingAddress(false)
      setAddrForm({ fullName: '', phone: '', street: '', city: '', postalCode: '', country: 'Madagascar' })
      loadProfile()
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur ajout adresse')
    } finally {
      setLoading(false)
    }
  }

  const deleteAddress = async (id: string) => {
    if (!window.confirm('Supprimer cette adresse ?')) return
    try {
      await api.delete(`/users/me/addresses/${id}`)
      toast.success('Adresse supprimée')
      loadProfile()
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur suppression adresse')
    }
  }

  if (!profile) return <div style={{ padding: 60, textAlign: 'center' }}>Chargement...</div>

  return (
    <div style={{ maxWidth: 600, margin: '40px auto', padding: '0 20px' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24 }}>
        <h1 style={{ fontSize: 24, fontWeight: 700 }}>Mon profil</h1>
        <div style={{ display: 'flex', gap: 10 }}>
          <button onClick={() => setIsChangingPwd(!isChangingPwd)} style={{ padding: '8px 16px', background: isChangingPwd ? '#e5e7eb' : '#f3f4f6', border: '1px solid #d1d5db', borderRadius: 8, cursor: 'pointer', fontWeight: 600 }}>
            {isChangingPwd ? 'Annuler' : 'Changer mot de passe'}
          </button>
          <button onClick={() => setIsEditing(!isEditing)} style={{ padding: '8px 16px', background: isEditing ? '#e5e7eb' : '#1a56db', color: isEditing ? '#374151' : '#fff', border: isEditing ? '1px solid #d1d5db' : 'none', borderRadius: 8, cursor: 'pointer', fontWeight: 600 }}>
            {isEditing ? 'Annuler' : 'Modifier'}
          </button>
        </div>
      </div>

      {isChangingPwd && (
        <form onSubmit={changePassword} style={{ background: '#fff', borderRadius: 16, padding: 24, marginBottom: 24, boxShadow: '0 1px 4px rgba(0,0,0,.06)', display: 'grid', gap: 12 }}>
          <h2 style={{ fontWeight: 600, marginBottom: 8 }}>Changer le mot de passe</h2>
          <input type="password" placeholder="Mot de passe actuel" required value={pwdForm.currentPassword} onChange={e => setPwdForm({ ...pwdForm, currentPassword: e.target.value })} style={{ padding: '10px', border: '1px solid #e5e7eb', borderRadius: 8 }} />
          <input type="password" placeholder="Nouveau mot de passe" required value={pwdForm.newPassword} onChange={e => setPwdForm({ ...pwdForm, newPassword: e.target.value })} style={{ padding: '10px', border: '1px solid #e5e7eb', borderRadius: 8 }} />
          <input type="password" placeholder="Confirmer nouveau mot de passe" required value={pwdForm.confirmPassword} onChange={e => setPwdForm({ ...pwdForm, confirmPassword: e.target.value })} style={{ padding: '10px', border: '1px solid #e5e7eb', borderRadius: 8 }} />
          <button type="submit" disabled={loading} style={{ padding: '10px', background: '#059669', color: '#fff', border: 'none', borderRadius: 8, fontWeight: 700, cursor: 'pointer', marginTop: 8 }}>
            Valider le changement
          </button>
        </form>
      )}

      {isEditing ? (
        <form onSubmit={updateProfile} style={{ background: '#fff', borderRadius: 16, padding: 32, boxShadow: '0 1px 4px rgba(0,0,0,.06)', display: 'grid', gap: 16 }}>
          <div>
            <label style={{ display: 'block', marginBottom: 6, fontWeight: 500, fontSize: 14 }}>Prénom</label>
            <input required value={form.firstName} onChange={e => setForm({ ...form, firstName: e.target.value })} style={{ width: '100%', padding: '10px', border: '1px solid #e5e7eb', borderRadius: 8, boxSizing: 'border-box' }} />
          </div>
          <div>
            <label style={{ display: 'block', marginBottom: 6, fontWeight: 500, fontSize: 14 }}>Nom</label>
            <input required value={form.lastName} onChange={e => setForm({ ...form, lastName: e.target.value })} style={{ width: '100%', padding: '10px', border: '1px solid #e5e7eb', borderRadius: 8, boxSizing: 'border-box' }} />
          </div>
          <div>
            <label style={{ display: 'block', marginBottom: 6, fontWeight: 500, fontSize: 14 }}>Téléphone</label>
            <input value={form.phone} onChange={e => setForm({ ...form, phone: e.target.value })} style={{ width: '100%', padding: '10px', border: '1px solid #e5e7eb', borderRadius: 8, boxSizing: 'border-box' }} />
          </div>
          <button type="submit" disabled={loading} style={{ padding: '12px', background: '#1a56db', color: '#fff', border: 'none', borderRadius: 8, fontWeight: 700, cursor: 'pointer', marginTop: 10 }}>
            Enregistrer les modifications
          </button>
        </form>
      ) : (
        <div style={{ background: '#fff', borderRadius: 16, padding: 32, boxShadow: '0 1px 4px rgba(0,0,0,.06)' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 20, marginBottom: 24 }}>
            <div style={{ width: 64, height: 64, borderRadius: '50%', background: '#1a56db', color: '#fff', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: 24, fontWeight: 700 }}>
              {profile.firstName?.[0]}{profile.lastName?.[0]}
            </div>
            <div>
              <p style={{ fontWeight: 700, fontSize: 18 }}>{profile.firstName} {profile.lastName}</p>
              <p style={{ color: '#6b7280' }}>{profile.email}</p>
            </div>
          </div>
          <div style={{ display: 'grid', gap: 12 }}>
            {[['Prénom', profile.firstName], ['Nom', profile.lastName], ['Email', profile.email], ['Téléphone', profile.phone || '-'], ['Rôle', profile.role]].map(([label, val]) => (
              <div key={label} style={{ display: 'flex', justifyContent: 'space-between', padding: '10px 0', borderBottom: '1px solid #f3f4f6' }}>
                <span style={{ color: '#6b7280' }}>{label}</span>
                <span style={{ fontWeight: 500 }}>{val}</span>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* SECTION ADRESSES */}
      <div style={{ marginTop: 32 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
          <h2 style={{ fontSize: 20, fontWeight: 700 }}>Mes adresses de livraison</h2>
          {!isAddingAddress && (
            <button onClick={() => setIsAddingAddress(true)} style={{ padding: '8px 16px', background: '#10b981', color: '#fff', border: 'none', borderRadius: 8, cursor: 'pointer', fontWeight: 600 }}>
              + Ajouter adresse
            </button>
          )}
        </div>

        {isAddingAddress && (
          <form onSubmit={addAddress} style={{ background: '#fff', borderRadius: 16, padding: 24, marginBottom: 24, boxShadow: '0 1px 4px rgba(0,0,0,.06)', display: 'grid', gap: 16 }}>
            <h3 style={{ fontWeight: 600 }}>Nouvelle adresse</h3>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 16 }}>
              <input placeholder="Nom complet (ex: Jean Dupont)" required value={addrForm.fullName} onChange={e => setAddrForm({ ...addrForm, fullName: e.target.value })} style={{ padding: '10px', border: '1px solid #e5e7eb', borderRadius: 8 }} />
              <input placeholder="Téléphone (ex: +261...)" value={addrForm.phone} onChange={e => setAddrForm({ ...addrForm, phone: e.target.value })} style={{ padding: '10px', border: '1px solid #e5e7eb', borderRadius: 8 }} />
            </div>
            <input placeholder="Adresse exacte (ex: Lot II M 34 Ankadifotsy)" required value={addrForm.street} onChange={e => setAddrForm({ ...addrForm, street: e.target.value })} style={{ padding: '10px', border: '1px solid #e5e7eb', borderRadius: 8 }} />
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 16 }}>
              <input placeholder="Ville (ex: Antananarivo)" required value={addrForm.city} onChange={e => setAddrForm({ ...addrForm, city: e.target.value })} style={{ padding: '10px', border: '1px solid #e5e7eb', borderRadius: 8 }} />
              <input placeholder="Code postal (ex: 101)" value={addrForm.postalCode} onChange={e => setAddrForm({ ...addrForm, postalCode: e.target.value })} style={{ padding: '10px', border: '1px solid #e5e7eb', borderRadius: 8 }} />
            </div>
            <div style={{ display: 'flex', gap: 10 }}>
              <button type="submit" disabled={loading} style={{ padding: '10px 20px', background: '#1a56db', color: '#fff', border: 'none', borderRadius: 8, fontWeight: 700, cursor: 'pointer' }}>
                Enregistrer l'adresse
              </button>
              <button type="button" onClick={() => setIsAddingAddress(false)} style={{ padding: '10px 20px', background: '#f3f4f6', border: 'none', borderRadius: 8, fontWeight: 700, cursor: 'pointer' }}>
                Annuler
              </button>
            </div>
          </form>
        )}

        <div style={{ display: 'grid', gap: 16 }}>
          {addresses.length === 0 && !isAddingAddress && (
            <div style={{ padding: 24, textAlign: 'center', background: '#f9fafb', borderRadius: 16, color: '#6b7280' }}>
              Aucune adresse enregistrée.
            </div>
          )}
          {addresses.map(a => (
            <div key={a.id} style={{ padding: 20, background: '#fff', borderRadius: 16, border: '1px solid #e5e7eb', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <div>
                <p style={{ fontWeight: 700, marginBottom: 4 }}>{a.fullName} <span style={{ color: '#6b7280', fontWeight: 400 }}>— {a.phone}</span></p>
                <p style={{ color: '#4b5563', fontSize: 14 }}>{a.street}</p>
                <p style={{ color: '#4b5563', fontSize: 14 }}>{a.city}, {a.postalCode} {a.country}</p>
              </div>
              <button onClick={() => deleteAddress(a.id)} style={{ padding: '6px 12px', background: '#fee2e2', color: '#dc2626', border: 'none', borderRadius: 6, cursor: 'pointer', fontSize: 13, fontWeight: 600 }}>
                Supprimer
              </button>
            </div>
          ))}
        </div>
      </div>
    </div>
  )
}

// ---- ChatPage ----

export const ChatPage = () => {
  const [conversations, setConversations] = useState<any[]>([])
  const [selected, setSelected]           = useState<any>(null)
  const [text, setText]                   = useState('')
  const [creating, setCreating]           = useState(false)

  // Utilisation du hook WebSocket
  const { messages, setMessages, connected } = useChat(selected?.id)

  const loadConversations = () => {
    api.get('/conversations').then(r => setConversations(r.data.data?.content || []))
  }

  useEffect(() => {
    loadConversations()
    const interval = setInterval(loadConversations, 20_000)
    return () => clearInterval(interval)
  }, [])

  const selectConv = (c: any) => {
    setSelected(c)
    api.get(`/conversations/${c.id}/messages`)
       .then(r => setMessages([...(r.data.data?.content || [])].reverse()))
    // Marquer comme lu
    api.patch(`/conversations/${c.id}/read`)
  }

  const createConversation = async () => {
    setCreating(true)
    try {
      const r = await api.post('/conversations', {
        subject: 'Nouvelle demande',
        firstMessage: 'Bonjour, j\'ai une question concernant ma commande.',
      })
      loadConversations()
      const newConv = r.data.data
      if (newConv?.id) {
        setSelected(newConv)
        setMessages([])
      }
    } catch (e: any) {
      toast.error(e.response?.data?.message || 'Erreur lors de la création')
    } finally {
      setCreating(false)
    }
  }

  const sendMessage = async () => {
    if (!text.trim() || !selected) return
    try {
      await api.post(`/conversations/${selected.id}/messages`, { content: text, messageType: 'TEXT' })
      setText('')
    } catch (e: any) {
      toast.error(e.response?.data?.message || "Impossible d'envoyer le message")
    }
  }

  return (
    <div style={{ display: 'flex', height: 'calc(100vh - 64px)' }}>
      {/* Sidebar conversations */}
      <div style={{ width: 280, borderRight: '1px solid #e5e7eb', background: '#fff', overflowY: 'auto', display: 'flex', flexDirection: 'column' }}>
        <div style={{ padding: 16, borderBottom: '1px solid #e5e7eb', fontWeight: 700 }}>Mes conversations</div>
        <div style={{ padding: '12px 16px', borderBottom: '1px solid #f3f4f6' }}>
          <button
            onClick={createConversation}
            disabled={creating}
            style={{ width: '100%', padding: '10px 0', background: creating ? '#9ca3af' : '#1a56db', color: '#fff', border: 'none', borderRadius: 10, cursor: creating ? 'not-allowed' : 'pointer', fontWeight: 600, fontSize: 14 }}
          >
            {creating ? 'Création...' : '+ Nouvelle conversation'}
          </button>
        </div>
        {conversations.length === 0 && <div style={{ padding: 20, color: '#9ca3af', textAlign: 'center', fontSize: 14 }}>Aucune conversation</div>}
        {conversations.map(c => (
          <div key={c.id} onClick={() => selectConv(c)}
            style={{ padding: '12px 16px', cursor: 'pointer', background: selected?.id === c.id ? '#eff6ff' : 'transparent', borderBottom: '1px solid #f3f4f6' }}>
            <p style={{ fontWeight: 600, marginBottom: 4, fontSize: 14 }}>{c.subject || 'Support'}</p>
            <p style={{ fontSize: 12, color: '#6b7280' }}>{c.status}</p>
            {c.unreadCount > 0 && (
              <span style={{ background: '#ef4444', color: '#fff', borderRadius: 10, fontSize: 11, padding: '1px 7px' }}>{c.unreadCount}</span>
            )}
          </div>
        ))}
      </div>

      {/* Zone messages */}
      <div style={{ flex: 1, display: 'flex', flexDirection: 'column' }}>
        {selected ? (
          <>
            <div style={{ flex: 1, overflowY: 'auto', padding: 20, display: 'flex', flexDirection: 'column', gap: 8 }}>
              {messages.length === 0 && (
                <div style={{ textAlign: 'center', color: '#9ca3af', marginTop: 40 }}>Aucun message pour le moment</div>
              )}
              {messages.map((m: any) => (
                <div key={m.id} style={{
                  alignSelf: m.sender?.role === 'CLIENT' ? 'flex-end' : 'flex-start',
                  background: m.sender?.role === 'CLIENT' ? '#1a56db' : '#f3f4f6',
                  color: m.sender?.role === 'CLIENT' ? '#fff' : '#111',
                  padding: '8px 14px', borderRadius: 12, maxWidth: '70%'
                }}>
                  {m.content}
                </div>
              ))}
            </div>
            <div style={{ padding: 16, borderTop: '1px solid #e5e7eb', display: 'flex', gap: 8 }}>
              <input
                value={text}
                onChange={e => setText(e.target.value)}
                onKeyDown={e => e.key === 'Enter' && sendMessage()}
                placeholder="Écrire un message..."
                style={{ flex: 1, padding: '10px 14px', borderRadius: 10, border: '1px solid #e5e7eb', fontSize: 14 }}
              />
              <button onClick={sendMessage} style={{ padding: '10px 20px', background: '#1a56db', color: '#fff', border: 'none', borderRadius: 10, cursor: 'pointer', fontWeight: 600 }}>Envoyer</button>
            </div>
          </>
        ) : (
          <div style={{ flex: 1, display: 'flex', alignItems: 'center', justifyContent: 'center', color: '#9ca3af' }}>
            Sélectionnez une conversation ou créez-en une nouvelle
          </div>
        )}
      </div>
    </div>
  )
}
