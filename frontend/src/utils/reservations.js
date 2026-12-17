export const statuts = { CONFIRMEE: 'Confirmée', EN_ATTENTE: 'En attente', ANNULEE: 'Annulée' }
export const zone = 'Africa/Casablanca'
export const aujourdHui = () => new Date().toLocaleDateString('sv-SE', { timeZone: zone })
export const heure = (iso) => iso.slice(11, 16)
export const jour = (iso) => iso.slice(0, 10).split('-').reverse().join('/')
export const moment = (iso) => jour(iso) + ' à ' + heure(iso)
export const horaires = (r) =>
  heure(r.dateHeureDebut) +
  ' – ' +
  (jour(r.dateHeureDebut) === jour(r.dateHeureFin) ? heure(r.dateHeureFin) : moment(r.dateHeureFin))

// Les dates de l’API sont des heures civiles marocaines, sans décalage navigateur.
export function ajouterMinutes(debut, minutes) {
  const fin = new Date(Date.parse(debut + 'Z') + Number(minutes) * 60000)
  return Number.isFinite(fin.getTime()) && fin.getUTCFullYear() <= 9999
    ? fin.toISOString().slice(0, 16)
    : ''
}
export const entier = (n) => Number.isInteger(+n) && +n > 0 && +n <= 2147483647
export const maintenant = () =>
  new Date().toLocaleString('sv-SE', { timeZone: zone }).replace(' ', 'T')
