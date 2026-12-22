import { apiRequest } from './api.js'

export const notificationService = {
  listMine: () => apiRequest('/notifications/mine'),
}
