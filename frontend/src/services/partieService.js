import { api } from '../api/client'

const url = '/parties'
export const getParties = (statut, signal) => api.get(url, { params: { statut }, signal })
export const demarrerPartie = (data) => api.post(url, data)
export const demarrerReservation = (id) => api.post(url + '/reservation/' + id)
export const cloturerPartie = (id) => api.patch(url + '/' + id + '/cloturer')
