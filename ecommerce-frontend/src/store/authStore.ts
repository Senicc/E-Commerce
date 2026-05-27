import { create } from 'zustand'
import { persist } from 'zustand/middleware'

export interface AuthUser {
  id        : string
  firstName : string
  lastName  : string
  email     : string
  avatarUrl : string | null
  role      : 'ADMIN' | 'CAISSIER' | 'CLIENT'
}

interface AuthState {
  user         : AuthUser | null
  accessToken  : string | null
  refreshToken : string | null
  setAuth      : (user: AuthUser, accessToken: string, refreshToken: string) => void
  logout       : () => void
  updateUser   : (user: Partial<AuthUser>) => void
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      user:         null,
      accessToken:  null,
      refreshToken: null,

      setAuth: (user, accessToken, refreshToken) =>
        set({ user, accessToken, refreshToken }),

      logout: () => {
        set({ user: null, accessToken: null, refreshToken: null })
        // Nettoyer le token dans axios (intercepteur)
        localStorage.removeItem('accessToken')
      },

      updateUser: (partial) =>
        set(state => ({
          user: state.user ? { ...state.user, ...partial } : null,
        })),
    }),
    {
      name: 'auth-storage',
      // Stocker aussi le token dans localStorage pour axios interceptor
      onRehydrateStorage: () => (state) => {
        if (state?.accessToken) {
          localStorage.setItem('accessToken', state.accessToken)
        }
      },
    }
  )
)
