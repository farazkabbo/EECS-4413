import { api } from './client.js' 

// Anything that changes the cart announces it, so the cart badge in the navbar stays current.
export const CART_CHANGED = 'fritz:cart-changed'
const announce = (result) => { window.dispatchEvent(new Event(CART_CHANGED)); return result }

// Cart (M7) - UC-12, UC-13 
export const getCart = () => api('/api/cart') 
export const addToCart = (vehicleId, optionIds = [], quantity = 1) => 
  api('/api/cart/items', { method: 'POST', body: { vehicleId, optionIds, quantity } }).then(announce) 
export const updateCartItem = (itemId, quantity) => 
  api(`/api/cart/items/${itemId}`, { method: 'PATCH', body: { quantity } }).then(announce) 
export const removeCartItem = (itemId) => api(`/api/cart/items/${itemId}`, { method: 'DELETE' }).then(announce) 

// Checkout (M8) - UC-14 
export const startCheckout = () => api('/api/checkout/start', { method: 'POST' }) 
export const confirmShipping = (checkoutId, address, acceptPriceChange = false) =>
  api(`/api/checkout/${checkoutId}/shipping`, {
    method: 'PUT', body: address, params: { acceptPriceChange },
  })
export const placeOrder = (checkoutId, card) => 
  api(`/api/checkout/${checkoutId}/place-order`, { method: 'POST', body: { card } }).then(announce) 
