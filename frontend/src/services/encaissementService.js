import { api } from '../api/client'
import { aujourdHui } from '../utils/reservations'

const url = '/encaissements'
export const modes = { ESPECES: 'Espèces', CARTE_BANCAIRE: 'Carte bancaire' }
const format = new Intl.NumberFormat('fr-FR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
export const mad = (n) => n == null ? 'À vérifier' : format.format(n) + ' MAD'
export const regler = (partieId, modePaiement) => api.post(url, { partieId, modePaiement })
export const reglerGroupe = (partieIds, modePaiement, totalAttendu) =>
  api.post(url + '/groupe', { partieIds, modePaiement, totalAttendu })
export const bilan = (signal, date) => api.get(url + '/statistiques', { signal, params: { date } })
export const impayes = (signal) => api.get(url + '/en-attente', { signal })
export const historique = (params, signal) => api.get(url, { params, signal })
export const graphiques = (date, signal) => Promise.all(
  ['/evolution', '/par-activite'].map((path) => api.get(url + path, { params: { date }, signal }))
)

export async function exporter(params) {
  const contenu = await api.get(url + '/export', { params, responseType: 'text' })
  const lien = document.createElement('a')
  lien.href = URL.createObjectURL(new Blob(['\uFEFF', contenu.replace(/^\uFEFF/, '')], { type: 'text/csv;charset=utf-8' }))
  lien.download = 'PlayPass_Recettes_' + aujourdHui() + '.csv'
  lien.click()
  setTimeout(() => URL.revokeObjectURL(lien.href), 1000)
}
