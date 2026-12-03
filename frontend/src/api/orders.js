import { api } from './client.js'

export const getMyOrders = () => api('/api/orders/mine')
