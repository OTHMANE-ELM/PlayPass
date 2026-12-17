export const activites = { BILLARD: 'Billard', BABY_FOOT: 'Baby-foot', PS5: 'PlayStation 5' }
export const libre = (p) => p.statut === 'LIBRE'
export const normaliser = (nom) => nom.trim().replace(/\s+/gu, ' ')
export const prix = (n) =>
  n.toLocaleString('fr-FR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })

export function valider(form, postes) {
  const erreurs = {}
  const nom = normaliser(form.nom).toLowerCase()
  if (!nom) erreurs.nom = 'Le nom du poste est obligatoire.'
  else if (postes.some((p) => p.id !== form.id && normaliser(p.nom).toLowerCase() === nom))
    erreurs.nom = 'Un poste portant ce nom existe déjà.'
  if (!activites[form.type]) erreurs.type = 'Choisissez une activité.'
  const tarif = String(form.tarifHoraire).replace(',', '.')
  if (!(Number(tarif) > 0)) erreurs.tarifHoraire = 'Le tarif horaire doit être supérieur à zéro.'
  else if (!/^\d{1,8}(\.\d{1,2})?$/.test(tarif))
    erreurs.tarifHoraire = 'Saisissez au maximum huit chiffres et deux décimales.'
  if (
    form.type === 'PS5' &&
    (!/^\d+$/.test(form.nombreManettes) ||
      +form.nombreManettes < 1 ||
      +form.nombreManettes > 2147483647)
  )
    erreurs.nombreManettes = 'Indiquez un nombre entier de manettes, au moins une.'
  return erreurs
}
