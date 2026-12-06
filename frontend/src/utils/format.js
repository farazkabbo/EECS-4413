const money = new Intl.NumberFormat('en-CA', { style: 'currency', currency: 'CAD', maximumFractionDigits: 0 }) 
const number = new Intl.NumberFormat('en-CA') 

export const formatPrice = (v) => (v == null ? '' : money.format(v))
// Bills (subtotal, tax, total) are shown to the cent so the lines add up exactly.
const exactMoney = new Intl.NumberFormat('en-CA', { style: 'currency', currency: 'CAD', minimumFractionDigits: 2 })
export const formatExactPrice = (v) => (v == null ? '' : exactMoney.format(v))
export const formatKm = (v) => (v == null ? '' : `${number.format(v)} km`) 
export const vehicleTitle = (v) => `${v.modelYear} ${v.brand} ${v.model}${v.trimName ? ' ' + v.trimName : ''}` 
export const titleCase = (s) => (s ? s.charAt(0) + s.slice(1).toLowerCase().replaceAll('_', ' ') : '') 
