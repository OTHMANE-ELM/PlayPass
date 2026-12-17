import { api } from '../api/client'

export const getAllPostes = (params) => api.get('/postes', { params })
export const getPosteById = (id) => api.get('/postes/' + id)
export const createPoste = (data) => api.post('/postes', data)
export const updatePoste = (id, data) => api.put('/postes/' + id, data)
export const deletePoste = (id) => api.delete('/postes/' + id)
export const updateEtatPoste = (id, etatTechnique) =>
  api.patch('/postes/' + id + '/etat', { etatTechnique })
export const getStatistiques = () => api.get('/postes/statistiques')
export const health = () => api.get('/health')
