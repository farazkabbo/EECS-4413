import { useEffect, useState } from 'react'
import { CART_CHANGED, getCart } from '../api/cart.js'

// Number of vehicles in the cart, for the navbar badge. Reloads when the cart changes and when the user
// signs in or out (signing in merges the guest cart into the account's cart).
export function useCartCount(userId) {
  const [count, setCount] = useState(0)

  useEffect(() => {
    let active = true
    const load = () => getCart()
      .then((cart) => { if (active) setCount(cart?.itemCount ?? 0) })
      .catch(() => { if (active) setCount(0) })
    load()
    window.addEventListener(CART_CHANGED, load)
    return () => { active = false; window.removeEventListener(CART_CHANGED, load) }
  }, [userId])

  return count
}
