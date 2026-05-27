import { api } from './api'

export type UUID = string

export type ProductImage = {
  id: UUID
  url: string
  altText?: string | null
  isPrimary: boolean
}

export type ProductVariant = {
  id: UUID
  sku: string
  color?: string | null
  size?: string | null
  material?: string | null
  effectivePrice: number
  stockQuantity: number
  lowStockThreshold?: number
  isInStock: boolean
  isLowStock: boolean
  imageUrl?: string | null
  isActive: boolean
}

export type Product = {
  id: UUID
  name: string
  slug: string
  description?: string | null
  shortDesc?: string | null
  basePrice: number
  comparePrice?: number | null
  costPrice?: number | null
  brand?: string | null
  mainImageUrl?: string | null
  isActive: boolean
  isFeatured: boolean
  isOnSale?: boolean
  avgRating?: number
  reviewCount?: number
  tags?: string[] | null
  category?: { id: UUID; name: string; slug: string } | null
  totalStock?: number
  variants?: ProductVariant[]
  images?: ProductImage[]
}

export type ApiResponse<T> = {
  success: boolean
  message?: string | null
  data: T
  timestamp?: string
}

export type PageResponse<T> = {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

function unwrap<T>(res: ApiResponse<T>): T {
  return res.data
}

export const productApi = {
  getBySlug: async (slug: string): Promise<Product> => {
    const { data } = await api.get<ApiResponse<Product>>(`/products/${slug}`)
    return unwrap(data)
  },

  getById: async (id: string): Promise<Product> => {
    const { data } = await api.get<ApiResponse<Product>>(`/products/${id}`)
    return unwrap(data)
  },

  // Compat ancienne route
  getByIdFallback: async (id: string): Promise<Product> => {
    const { data } = await api.get<ApiResponse<Product>>(`/products/id/${id}`)
    return unwrap(data)
  },

  list: async (params?: { page?: number; size?: number }) => {
    const { data } = await api.get<ApiResponse<PageResponse<Product>>>(`/products`, {
      params: { page: params?.page ?? 0, size: params?.size ?? 20 },
    })
    return unwrap(data)
  },

  create: async (payload: any) => {
    const { data } = await api.post<ApiResponse<Product>>(`/products`, payload)
    return unwrap(data)
  },

  update: async (id: string, payload: any) => {
    const { data } = await api.put<ApiResponse<Product>>(`/products/${id}`, payload)
    return unwrap(data)
  },

  // Images
  addImage: async (productId: string, payload: { url: string; altText?: string; isPrimary?: boolean; sortOrder?: number }) => {
    const { data } = await api.post<ApiResponse<Product>>(`/products/${productId}/images`, {
      url: payload.url,
      altText: payload.altText ?? null,
      isPrimary: Boolean(payload.isPrimary),
      sortOrder: payload.sortOrder ?? null,
    })
    return unwrap(data)
  },

  deleteImage: async (productId: string, imageId: string) => {
    const { data } = await api.delete<ApiResponse<Product>>(`/products/${productId}/images/${imageId}`)
    return unwrap(data)
  },

  setPrimaryImage: async (productId: string, imageId: string) => {
    const { data } = await api.patch<ApiResponse<Product>>(`/products/${productId}/images/${imageId}/primary`)
    return unwrap(data)
  },

  reorderImages: async (productId: string, imageIds: string[]) => {
    const { data } = await api.put<ApiResponse<Product>>(`/products/${productId}/images/reorder`, { imageIds })
    return unwrap(data)
  },

  // Upload via backend -> Cloudinary
  uploadFile: async (file: File, folder = 'products'): Promise<{ url: string; publicId: string; fileName: string }> => {
    const form = new FormData()
    form.append('file', file)
    const { data } = await api.post(`/files/upload`, form, {
      params: { folder },
      headers: { 'Content-Type': 'multipart/form-data' },
    })
    return data.data
  },
}

