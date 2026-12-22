export function formatCurrency(amountInPaise) {
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(amountInPaise / 100)
}

export default formatCurrency
