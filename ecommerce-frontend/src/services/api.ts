import axios from 'axios'
import { useAuthStore } from '../store/authStore'

/** En dev, forcer le proxy Vite (`/api`) évite les blocages CORS (ex: localhost vs 127.0.0.1). */
function resolveApiBaseUrl(): string {
  if (import.meta.env.DEV) return '/api'
  return import.meta.env.VITE_API_URL || '/api'
}

export const api = axios.create({
  baseURL: resolveApiBaseUrl(),
  headers: { 'Content-Type': 'application/json' },
})

// ---- Injecter le token JWT sur chaque requête ----
api.interceptors.request.use(config => {
  const token = useAuthStore.getState().accessToken
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

// ---- Rafraîchir le token automatiquement si 401 ----
let isRefreshing = false
let failedQueue: Array<{ resolve: Function; reject: Function }> = []

const processQueue = (error: any, token: string | null) => {
  failedQueue.forEach(p => error ? p.reject(error) : p.resolve(token))
  failedQueue = []
}

api.interceptors.response.use(
  res => res,
  async error => {
    const originalRequest = error.config

    if (error.response?.status === 401 && !originalRequest._retry) {

      const { refreshToken, setAuth, logout, user } = useAuthStore.getState()

      // ✅ Si pas de refreshToken = utilisateur non connecté
      // Ne pas rediriger vers login — laisser la requête échouer silencieusement
      if (!refreshToken) {
        return Promise.reject(error)
      }

      if (isRefreshing) {
        return new Promise((resolve, reject) => {
          failedQueue.push({ resolve, reject })
        }).then(token => {
          originalRequest.headers.Authorization = `Bearer ${token}`
          return api(originalRequest)
        })
      }

      originalRequest._retry = true
      isRefreshing = true

      try {
        const { data } = await axios.post(
          `${resolveApiBaseUrl()}/auth/refresh`,
          null,
          { params: { refreshToken } }
        )
        const { accessToken: newAccess, refreshToken: newRefresh } = data.data
        setAuth(user!, newAccess, newRefresh)
        localStorage.setItem('accessToken', newAccess)
        processQueue(null, newAccess)
        originalRequest.headers.Authorization = `Bearer ${newAccess}`
        return api(originalRequest)
      } catch (refreshError) {
        processQueue(refreshError, null)
        logout()
        // ✅ Rediriger vers login seulement si le refresh échoue
        // (token expiré pour un utilisateur connecté)
        window.location.href = '/login'
        return Promise.reject(refreshError)
      } finally {
        isRefreshing = false
      }
    }

    return Promise.reject(error)
  }
)