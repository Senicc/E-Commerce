// ProductDetail.tsx
export { ProductDetail } from './ProductDetail'

// Stub pages — à développer
import { useParams } from 'react-router-dom'
import { useQuery, useMutation } from '@tanstack/react-query'
import { api } from '../services/api'
import { CheckoutPayment } from '../components/payment/CheckoutPayment'
import { useCartStore } from '../store/cartStore'
import { useState } from 'react'
import { ShoppingCart, Star } from 'lucide-react'
import toast from 'react-hot-toast'
import { useAuthStore } from '../store/authStore'
