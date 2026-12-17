import { useRef, useState } from 'react'
import { RefreshCw } from 'lucide-react'
import Modal from './common/Modal'
import ModePaiement from './ModePaiement'
import { mad, reglerGroupe } from '../services/encaissementService'
import { jour } from '../utils/reservations'

export default function ReglementGroupeModal({ lignes, date, fermer, succes, actualiser }) {
  const [selection, modifier] = useState(() => new Set(lignes.map(p => p.partieId)))
  const [mode, choisir] = useState('')
  const [attente, patienter] = useState(false)
  const [erreur, signaler] = useState('')
  const verrou = useRef(false)
  const total = lignes.reduce((somme, p) =>
    somme + (selection.has(p.partieId) ? Math.round(p.montant * 100) : 0), 0) / 100

  function cocher(id) {
    const suivante = new Set(selection)
    if (suivante.has(id)) suivante.delete(id)
    else suivante.add(id)
    modifier(suivante)
  }

  async function confirmer() {
    if (verrou.current || !mode || !selection.size) return
    verrou.current = true
    patienter(true)
    try {
      const recu = await reglerGroupe([...selection], mode, total)
      const texte = recu.nombre === 1 ? '1 partie encaissée' : recu.nombre + ' parties encaissées'
      succes(texte + ' avec succès — ' + mad(recu.total))
    } catch (e) {
      signaler(e.message + ' Actualisez la liste avant de réessayer.')
      patienter(false)
    }
  }

  return (
    <Modal titre="Encaissement groupé" {...{ fermer, attente }}>
      <div className="receipt group-receipt">
        <div className="group-summary">
          <span>{jour(date)}</span>
          <strong aria-live="polite">{selection.size} / {lignes.length} {lignes.length === 1 ? 'partie' : 'parties'}</strong>
        </div>
        <div className="group-items">
          {lignes.map(p => (
            <label key={p.partieId}>
              <input type="checkbox" checked={selection.has(p.partieId)} disabled={attente || !!erreur}
                onChange={() => cocher(p.partieId)} />
              <span>{p.nomPoste}<small>{p.finReelle.slice(11,19)}{p.nomClient && ' · ' + p.nomClient}</small></span>
              <strong>{mad(p.montant)}</strong>
            </label>
          ))}
        </div>
        <div className="receipt-total" aria-live="polite">
          Total à encaisser
          <strong>{mad(total)}</strong>
        </div>
        <ModePaiement mode={mode} choisir={choisir} attente={attente || !!erreur} />
        {erreur ? <em role="alert">{erreur}</em>
          : <p>Confirmez-vous avoir reçu le montant total des parties sélectionnées ?</p>}
      </div>
      <footer>
        <button disabled={attente} onClick={fermer}>Annuler</button>
        {erreur
          ? <button className="primary" onClick={actualiser}><RefreshCw />Actualiser la liste</button>
          : <button className="primary" disabled={attente || !mode || !selection.size} onClick={confirmer}>
              {attente ? 'Enregistrement…' : "Confirmer l'encaissement"}
            </button>}
      </footer>
    </Modal>
  )
}
