import { useRef, useState } from 'react'
import ModePaiement from './ModePaiement'
import { Wallet } from 'lucide-react'
import Modal from './common/Modal'
import { Illustration } from './common/Activite'
import { mad, modes, regler } from '../services/encaissementService'
import { dureeReelle } from '../utils/parties'
import { jour } from '../utils/reservations'

const instant = (date) => date ? jour(date) + ' · ' + date.slice(11, 19) : 'À vérifier'

export default function ReglementModal({ partie: p, recap, fermer, succes, actualiser }) {
  const [paiement, proceder] = useState(!recap)
  const [mode, choisir] = useState('')
  const [attente, patienter] = useState(false)
  const [erreur, signaler] = useState('')
  const verrou = useRef(false)
  const paye = p.statutPaiement === 'PAYE'
  const titre = paye ? 'Détail du règlement' : paiement ? 'Encaisser la partie' : 'Partie clôturée'
  async function confirmer() {
    if (!mode || verrou.current) return
    verrou.current = true
    patienter(true)
    signaler('')
    try {
      await regler(p.partieId ?? p.id, mode)
      succes('Règlement enregistré · ' + mad(p.montant))
    } catch (e) {
      signaler(e.message)
      actualiser()
      patienter(false)
      verrou.current = false
    }
  }
  return (
    <Modal {...{ titre, fermer, attente }}>
      <div className="receipt">
        <div className="flex items-center gap-3">
          <Illustration type={p.activite} />
          <div>
            <h3>{p.nomPoste}</h3>
            <p>{p.nomClient || 'Sans réservation'} · {p.nombreJoueurs} joueur{p.nombreJoueurs > 1 ? 's' : ''}</p>
          </div>
        </div>
        <dl>
          <div><dt>Début réel</dt><dd>{instant(p.debutReel)}</dd></div>
          <div><dt>Fin réelle</dt><dd>{instant(p.finReelle)}</dd></div>
          <div><dt>Durée jouée</dt><dd>{p.dureeReelleSecondes == null ? 'À vérifier' : dureeReelle(p.dureeReelleSecondes)}</dd></div>
          <div><dt>Tarif horaire</dt><dd>{mad(p.tarifHoraire)}</dd></div>
          {paye && <>
            <div><dt>Règlement</dt><dd>{instant(p.datePaiement)}</dd></div>
            <div><dt>Mode</dt><dd>{modes[p.modePaiement]}</dd></div>
            <div><dt>Référence</dt><dd>{p.reference}</dd></div>
          </>}
        </dl>
        <div className="receipt-total">
          {paye ? 'Montant encaissé' : 'Total à payer'}
          <strong>{mad(p.montant)}</strong>
        </div>
        {paiement && !paye && <ModePaiement {...{ mode, choisir, attente }} />}
        {erreur && <em role="alert">{erreur}</em>}
      </div>
      <footer>
        <button disabled={attente} onClick={fermer}>{paye ? 'Fermer le détail' : paiement ? 'Annuler' : 'Encaisser plus tard'}</button>
        {!paye && (paiement
          ? <button className="primary" disabled={!mode || attente} onClick={confirmer}>
              {attente ? 'Enregistrement…' : 'Confirmer le règlement'}
            </button>
          : <button className="primary" disabled={p.montant == null} onClick={() => proceder(true)}>
              <Wallet />Encaisser maintenant
            </button>)}
      </footer>
    </Modal>
  )
}
