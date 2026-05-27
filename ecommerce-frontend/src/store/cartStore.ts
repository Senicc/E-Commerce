import { create } from 'zustand'
import { persist } from 'zustand/middleware'

interface CartState {
  itemCount : number
  setCount  : (n: number) => void
  increment : () => void
  reset     : () => void
}

export const useCartStore = create<CartState>()(
  persist(
    (set) => ({
      itemCount: 0,
      setCount:  (n) => set({ itemCount: n }),
      increment: () => set(s => ({ itemCount: s.itemCount + 1 })),
      reset:     () => set({ itemCount: 0 }),
    }),
    { name: 'cart-count' }
  )
)
