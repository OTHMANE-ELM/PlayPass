import { useState } from 'react'
import Modal from '../common/Modal'
import { activites, normaliser, valider } from '../../utils/postes'
import { createPoste, updatePoste, deletePoste } from '../../services/posteService'

export default function PosteModal({ action, postes, fermer, succes }) {
  const { poste, suppression } = action
  const [form, setForm] = useState({
    id: poste?.id,
    nom: poste?.nom ?? '',
    type: poste?.type ?? '',
    tarifHoraire: poste?.tarifHoraire ?? '',
    nombreManettes: poste?.nombreManettes ?? '',
    etatTechnique: poste?.etatTechnique ?? 'EN_SERVICE',
    description: poste?.description ?? '',
  })
  const [erreurs, setErreurs] = useState({})
  const [attente, patienter] = useState(false)
  const titre = suppression
    ? 'Supprimer le poste'
    : poste
      ? 'Modifier le poste'
      : 'Ajouter un poste'

  function champ(nom) {
    return {
      name: nom,
      value: form[nom],
      'aria-invalid': !!erreurs[nom],
      onChange: (e) => {
        const valeur = e.target.value
        setForm({
          ...form,
          [nom]: valeur,
          ...(nom === 'type' && valeur !== 'PS5' ? { nombreManettes: '' } : {}),
        })
        setErreurs({ ...erreurs, [nom]: null, general: null })
      },
    }
  }

  async function envoyer(e) {
    e.preventDefault()
    if (attente) return
    if (!suppression) {
      const validation = valider(form, postes)
      setErreurs(validation)
      if (Object.keys(validation).length) return
    }
    patienter(true)
    try {
      if (suppression) await deletePoste(poste.id)
      else {
        const data = {
          nom: normaliser(form.nom),
          type: form.type,
          etatTechnique: form.etatTechnique,
          tarifHoraire: Number(String(form.tarifHoraire).replace(',', '.')),
          nombreManettes: form.type === 'PS5' ? Number(form.nombreManettes) : null,
          description: form.description.trim() || null,
        }
        if (poste) await updatePoste(poste.id, data)
        else await createPoste(data)
      }
      succes(suppression ? 'Poste supprimé.' : poste ? 'Poste modifié.' : 'Poste ajouté.')
    } catch (e) {
      setErreurs(Object.keys(e.champs || {}).length ? e.champs : { general: e.message })
      patienter(false)
    }
  }

  return (
    <Modal {...{ titre, fermer, attente }}>
      <form onSubmit={envoyer} noValidate>
        {suppression ? (
          <p>
            Supprimer définitivement le poste <strong>« {poste.nom} »</strong> ?
          </p>
        ) : (
          <div className="grid gap-4">
            <label>
              Nom du poste
              <input {...champ('nom')} maxLength="100" autoComplete="off" />
              <em>{erreurs.nom}</em>
            </label>
            <label>
              Type d’activité
              <select {...champ('type')}>
                <option value="">Choisir une activité</option>
                {Object.entries(activites).map(([t, l]) => (
                  <option key={t} value={t}>
                    {l}
                  </option>
                ))}
              </select>
              <em>{erreurs.type}</em>
            </label>
            <div className="grid sm:grid-cols-2 gap-4">
              <label>
                Tarif horaire (MAD)
                <input inputMode="decimal" {...champ('tarifHoraire')} />
                <em>{erreurs.tarifHoraire}</em>
              </label>
              <label>
                État technique
                <select {...champ('etatTechnique')}>
                  <option value="EN_SERVICE">En service</option>
                  <option value="HORS_SERVICE">Hors service</option>
                </select>
                <em>{erreurs.etatTechnique}</em>
              </label>
            </div>
            {form.type === 'PS5' && (
              <label>
                Nombre de manettes
                <input inputMode="numeric" {...champ('nombreManettes')} />
                <em>{erreurs.nombreManettes}</em>
              </label>
            )}
            <label>
              Description (facultatif)
              <textarea rows="3" maxLength="1000" {...champ('description')} />
              <em>{erreurs.description}</em>
            </label>
          </div>
        )}
        <em role="alert">{erreurs.general}</em>
        <footer>
          <button type="button" disabled={attente} onClick={fermer}>
            Annuler
          </button>
          <button className={suppression ? 'danger' : 'primary'} disabled={attente}>
            {attente ? 'Traitement…' : suppression ? 'Supprimer' : 'Enregistrer'}
          </button>
        </footer>
      </form>
    </Modal>
  )
}
