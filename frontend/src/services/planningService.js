import { api } from '../api/client'

export const planning = (date, typeActivite, signal) =>
  api.get('/planning', { params: { date: date || undefined, typeActivite: typeActivite || undefined }, signal })

export const detailPlanning = (e, signal) => api.get(
  e.type === 'RESERVATION' ? '/reservations/' + e.id : '/parties/' + e.partieId,
  { signal },
)
