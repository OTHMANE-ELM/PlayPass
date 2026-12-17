import { civil } from './parties'
import { heure } from './reservations'

export const jourMs = 86400000
export const pas = 15 * 60000
export const largeur = 24 * 144
export const iso = (instant) => new Date(instant).toISOString().slice(0, 19)
export const position = (instant, base) => ((instant - base) * largeur) / jourMs
export const plage = (e) => heure(e.debut) + ' – ' + (e.fin.slice(0, 10) === e.debut.slice(0, 10) ? heure(e.fin) : '24:00')
export const statuts = {
  EN_COURS: 'En cours',
  CONFIRMEE: 'Réservation',
  TERMINEE: 'Terminée',
  TRANSFERT_PREVU: 'Transfert prévu',
  TRANSFERT_EFFECTUE: 'Créneau protégé',
  DEPASSEMENT: 'Dépassement',
}

export function libelle(e) {
  if (e.type === 'TRANSFERT' && e.statut === 'TRANSFERT_EFFECTUE') return 'Attente du transfert'
  if (e.type === 'PARTIE' && e.precision) return 'Transférée'
  return statuts[e.statut]
}

// Les intervalles sont semi-ouverts. Un événement contigu réutilise la même piste.
export function pistes(evenements) {
  const fins = []
  const blocs = evenements.map((e) => {
    const debut = civil(e.debut)
    const fin = civil(e.fin)
    const libre = fins.findIndex((t) => t <= debut)
    const niveau = libre < 0 ? fins.length : libre
    fins[niveau] = fin
    return { ...e, niveau, largeur: position(fin, debut) }
  })
  return { blocs, niveaux: Math.max(1, fins.length) }
}

// Même en vue filtrée, un événement masqué n’est jamais considéré comme libre.
export function disponibilites(p, base, maintenant) {
  if (p.etatTechnique === 'HORS_SERVICE' || p.liberationInconnue) return []
  let debut = Math.max(base, maintenant)
  const libres = []
  for (const e of p.evenements) {
    const avant = civil(e.debut)
    if (debut < avant) libres.push([debut, avant])
    debut = Math.max(debut, civil(e.fin))
  }
  if (debut < base + jourMs) libres.push([debut, base + jourMs])
  return libres
}

export function preselection(p, intervalle, clic, maintenant) {
  const [a, b] = intervalle
  const premier = Math.ceil(Math.max(a, maintenant + 1000) / 60000) * 60000
  const quart = Math.floor(clic / pas) * pas
  const debut = Math.max(premier, quart)
  const dureeMinutes = Math.min(60, Math.floor((b - debut) / 60000))
  if (dureeMinutes < 1) return null
  return { posteId: p.posteId, typeActivite: p.typeActivite, dateHeureDebut: iso(debut), dureeMinutes }
}
