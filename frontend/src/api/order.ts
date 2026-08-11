import { http } from './http'
import type { ApiResponse, Order, OrderListParams, OrderStatus, PageResult } from '@/types/api'

export async function createOrder(goodsId: string): Promise<Order> {
  const response = await http.post<ApiResponse<Order>>('/orders/create', { goodsId })
  return response.data.data
}

export async function fetchOrderList(params: OrderListParams): Promise<PageResult<Order>> {
  const endpoint = params.role === 'SELLER' ? '/orders/seller' : '/orders/my'
  const response = await http.get<ApiResponse<PageResult<Order>>>(endpoint, {
    params: { page: params.page, size: params.size, status: params.status },
  })
  return response.data.data
}

export async function fetchOrderDetail(id: string): Promise<Order> {
  const response = await http.get<ApiResponse<Order>>(`/orders/${id}`)
  return response.data.data
}

export async function updateOrderStatus(id: string, status: OrderStatus): Promise<Order> {
  const response = await http.put<ApiResponse<Order>>(`/orders/${id}/status`, { status })
  return response.data.data
}

export async function confirmOrder(id: string): Promise<Order> {
  return (await http.put<ApiResponse<Order>>(`/orders/${id}/confirm`)).data.data
}

export async function completeOrder(id: string): Promise<Order> {
  return (await http.put<ApiResponse<Order>>(`/orders/${id}/complete`)).data.data
}

export async function cancelOrder(id: string): Promise<Order> {
  return (await http.put<ApiResponse<Order>>(`/orders/${id}/cancel`)).data.data
}
