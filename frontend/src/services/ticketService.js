import { apiRequest } from './api.js'

export const ticketService = {
  create: (registrationId) => apiRequest(`/tickets/${registrationId}`, { method: 'POST' }),
  getQr: (ticketId) => apiRequest(`/tickets/${ticketId}/qr`, { responseType: 'blob' }),
  downloadPdf: (ticketId) => apiRequest(`/tickets/${ticketId}/pdf`, { responseType: 'blob' }),
  listMine: () => apiRequest('/registrations/my-tickets'),
}
