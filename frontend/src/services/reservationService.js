import { api } from '../api/client'

const url = '/reservations'
export const getReservations = (params, signal) => api.get(url, { params, signal })
export const getReservationById = (id) => api.get(url + '/' + id)
export const createReservation = (data) => api.post(url, data)
export const updateReservation = (id, data) => api.put(url + '/' + id, data)
export const confirmReservation = (id, version) =>
  api.patch(url + '/' + id + '/confirmer', null, { params: { version } })
export const cancelReservation = (id, version) =>
  api.patch(url + '/' + id + '/annuler', null, { params: { version } })
export const getDisponibilites = (params, signal) =>
  api.get(url + '/disponibilites', { params, signal })
export const getReservationStatistiques = (date, signal) =>
  api.get(url + '/statistiques', { params: { date }, signal })
