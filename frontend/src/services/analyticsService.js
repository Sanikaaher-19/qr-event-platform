import { apiRequest } from './api.js'

export const analyticsService = {
  tickets: () => apiRequest('/analytics/organizer/tickets'),
  reports: () => apiRequest('/analytics/organizer/reports'),
}
