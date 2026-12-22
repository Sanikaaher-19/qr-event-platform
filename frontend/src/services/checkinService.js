import { apiRequest } from './api.js'

export const checkinService = {
  scan: (qrToken) => apiRequest('/checkins/scan', { method: 'POST', body: { qrToken } }),
}
