import { jour } from './reservations'

// Les dates sont des heures civiles de Casablanca. Ignorer le fuseau de la machine du gérant.
export const civil = (iso) => Date.parse(iso + 'Z')
export const horaire = (iso, reference) =>
  (jour(iso) === jour(reference) ? '' : jour(iso) + ' · ') + iso.slice(11, 19)
export const chrono = (secondes) => {
  const n = Math.max(0, Math.floor(secondes))
  return [Math.floor(n / 3600), Math.floor(n / 60) % 60, n % 60]
    .map((v) => String(v).padStart(2, '0'))
    .join(':')
}
export function dureeReelle(secondes) {
  const h = Math.floor(secondes / 3600)
  const m = Math.floor(secondes / 60) % 60
  const s = secondes % 60
  return [h && h + ' h', m && m + ' min', (s || !secondes) && s + ' s'].filter(Boolean).join(' ')
}
