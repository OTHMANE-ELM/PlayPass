import { api } from '../api/client'

const partie = (id) => '/parties/' + id
export const propositions = (id, minutes) =>
  api.get(partie(id) + '/propositions', { params: { minutes } })
export const decider = (id, demande) => api.post(partie(id) + '/decisions', demande)
export const journal = (id, signal) => api.get(partie(id) + '/decisions', { signal })
export const traiterTransfert = (id, transfert, action) =>
  api.patch(partie(id) + '/transferts/' + transfert + '/' + action)
