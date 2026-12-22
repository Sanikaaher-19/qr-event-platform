import { apiRequest } from './api.js'

export const registrationService = {
  create: (eventId) => apiRequest('/registrations', {
    method: 'POST',
    body: { eventId },
  }),
}
