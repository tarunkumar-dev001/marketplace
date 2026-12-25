import { apiClient } from './client'
import type { ApiResponse } from '../types/api'
import type { Product } from '../types/product'

export interface Review { id: number; productId: number; customerId: number; rating: number; title?: string; comment?: string; status: string }
export interface ReviewRequest { productId: number; orderId: number; rating: number; title?: string; comment?: string }

export async function getReviews(productId: number): Promise<Review[]> {
  const response = await apiClient.get<ApiResponse<Review[]>>(`/api/products/${productId}/reviews`)
  return response.data.data ?? []
}
export async function createReview(request: ReviewRequest): Promise<Review> {
  const response = await apiClient.post<ApiResponse<Review>>('/api/reviews', request)
  if (!response.data.data) throw new Error('Review submission failed.')
  return response.data.data
}
export async function getWishlist(): Promise<Product[]> {
  const response = await apiClient.get<ApiResponse<Product[]>>('/api/wishlist')
  return response.data.data ?? []
}
export async function addWishlist(productId: number): Promise<Product[]> {
  const response = await apiClient.post<ApiResponse<Product[]>>(`/api/wishlist/${productId}`)
  return response.data.data ?? []
}
export async function removeWishlist(productId: number): Promise<Product[]> {
  const response = await apiClient.delete<ApiResponse<Product[]>>(`/api/wishlist/${productId}`)
  return response.data.data ?? []
}
