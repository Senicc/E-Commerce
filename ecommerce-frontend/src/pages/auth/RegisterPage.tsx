import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Link, useNavigate } from 'react-router-dom'
import { useMutation } from '@tanstack/react-query'
import toast from 'react-hot-toast'
import { api } from '../../services/api'
import { useAuthStore } from '../../store/authStore'

const schema = z.object({
  firstName: z.string().min(2, 'Prénom trop court'),
  lastName:  z.string().min(2, 'Nom trop court'),
  email:     z.string().email('Email invalide'),
  phone:     z.string().optional(),
  password:  z.string()
    .min(8, 'Minimum 8 caractères')
    .regex(/[A-Z]/, 'Au moins une majuscule')
    .regex(/[0-9]/, 'Au moins un chiffre'),
  confirm:   z.string(),
}).refine(d => d.password === d.confirm, {
  message: 'Les mots de passe ne correspondent pas',
  path: ['confirm'],
})
type FormData = z.infer<typeof schema>

export function RegisterPage() {
  const { setAuth } = useAuthStore()
  const navigate    = useNavigate()

  const { register, handleSubmit, formState: { errors } } = useForm<FormData>({
    resolver: zodResolver(schema),
  })

  const mutation = useMutation({
    mutationFn: ({ confirm, ...data }: FormData) => api.post('/auth/register', data),
    onSuccess: ({ data }) => {
      const { accessToken, refreshToken, user } = data.data
      setAuth(user, accessToken, refreshToken)
      localStorage.setItem('accessToken', accessToken)
      toast.success('Compte créé ! Bienvenue 🎉')
      navigate('/')
    },
    onError: (err: any) => {
      toast.error(err.response?.data?.message || 'Erreur lors de la création du compte')
    },
  })

  const Field = ({ name, label, type = 'text' }: { name: keyof FormData; label: string; type?: string }) => (
    <div>
      <label className="block text-sm font-medium text-gray-700 mb-1">{label}</label>
      <input {...register(name)} type={type}
        className="w-full px-4 py-2.5 border border-gray-200 rounded-lg text-sm
                   focus:outline-none focus:ring-2 focus:ring-primary-500" />
      {errors[name] && <p className="text-red-500 text-xs mt-1">{errors[name]?.message as string}</p>}
    </div>
  )

  return (
    <div className="min-h-screen flex items-center justify-center bg-gray-50 px-4 py-10">
      <div className="w-full max-w-md bg-white rounded-2xl shadow-sm border border-gray-100 p-8">
        <div className="text-center mb-8">
          <h1 className="text-2xl font-bold text-gray-900">Créer un compte</h1>
          <p className="text-gray-500 text-sm mt-1">Rejoignez ShopMG dès aujourd'hui</p>
        </div>

        <form onSubmit={handleSubmit(d => mutation.mutate(d))} className="space-y-4">
          <div className="grid grid-cols-2 gap-4">
            <Field name="firstName" label="Prénom" />
            <Field name="lastName"  label="Nom" />
          </div>
          <Field name="email"    label="Email"     type="email" />
          <Field name="phone"    label="Téléphone (optionnel)" />
          <Field name="password" label="Mot de passe"          type="password" />
          <Field name="confirm"  label="Confirmer"             type="password" />

          <button type="submit" disabled={mutation.isPending}
            className="w-full py-3 bg-primary-600 text-white rounded-lg font-semibold text-sm
                       hover:bg-primary-700 transition-colors disabled:opacity-60 mt-2">
            {mutation.isPending ? 'Création...' : 'Créer mon compte'}
          </button>
        </form>

        <p className="text-center text-sm text-gray-500 mt-6">
          Déjà un compte ?{' '}
          <Link to="/login" className="text-primary-600 font-medium hover:underline">Se connecter</Link>
        </p>
      </div>
    </div>
  )
}
