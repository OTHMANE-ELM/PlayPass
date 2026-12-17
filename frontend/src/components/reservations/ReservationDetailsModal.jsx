import { useState } from 'react'
import { moment, jour, horaires } from '../../utils/reservations'
import { activites } from '../../utils/postes'
import Modal from '../common/Modal'
import { Badge } from './ReservationTable'
import { confirmReservation, cancelReservation } from '../../services/reservationService'

export default function ReservationDetailsModal({
  reservation: r,
  mode,
  succes,
  fermer,
  rafraichir,
  ouvrir,
}) {
  const [attente, patienter] = useState(false)
  const [erreur, signaler] = useState('')
  const annuler = mode === 'annuler'
  const detail = mode === 'detail'
  const titre = detail
    ? 'Réservation n° ' + r.id
    : annuler
      ? 'Annuler la réservation'
      : 'Confirmer la réservation'
  async function valider() {
    if (attente) return
    patienter(true)
    try {
      await (annuler ? cancelReservation : confirmReservation)(r.id, r.version)
      succes(annuler ? 'Réservation annulée.' : 'Réservation confirmée.')
    } catch (e) {
      signaler(e.message)
      patienter(false)
      rafraichir()
    }
  }
  const valeurs = {
    Client: r.nomClient,
    Téléphone: r.telephoneClient,
    Activité: activites[r.typeActivite],
    Poste: r.nomPoste,
    Début: moment(r.dateHeureDebut),
    Fin: moment(r.dateHeureFin),
    Durée: r.dureeMinutes + ' min',
    Joueurs: r.nombreJoueurs,
    Commentaire: r.commentaire,
    Création: moment(r.dateCreation),
    ...(r.dateAnnulation ? { Annulation: moment(r.dateAnnulation) } : {}),
  }
  return (
    <Modal {...{ titre, fermer, attente }}>
      {detail ? (
        <>
          <Badge r={r} />
          <dl className="details">
            {Object.entries(valeurs).map(([k, v]) => (
              <div key={k}>
                <dt>{k}</dt>
                <dd>{v || '—'}</dd>
              </div>
            ))}
          </dl>
        </>
      ) : (
        <>
          <p>
            Voulez-vous {annuler ? 'annuler' : 'confirmer'} la réservation de{' '}
            <strong>{r.nomClient}</strong> sur <strong>{r.nomPoste}</strong> le{' '}
            {jour(r.dateHeureDebut)} ({horaires(r)}) ?
          </p>
          {annuler && r.statut === 'CONFIRMEE' && (
            <p className="mt-2">Le créneau sera immédiatement libéré.</p>
          )}
          <em role="alert">{erreur}</em>
        </>
      )}
      <footer>
        <button disabled={attente} onClick={fermer}>
          Retour
        </button>
        {detail && ouvrir && !r.partieDemarree && !r.passee && r.statut === 'CONFIRMEE' && <>
          <button onClick={() => ouvrir({ reservation: r })}>Modifier</button>
          <button className="danger" onClick={() => ouvrir({ mode: 'annuler', reservation: r })}>Annuler la réservation</button>
          {r.demarrable && <button className="primary" onClick={() => ouvrir({ mode: 'demarrer', reservation: r })}>Démarrer la partie</button>}
        </>}
        {!detail && (
          <button disabled={attente} className={annuler ? 'danger' : 'primary'} onClick={valider}>
            {annuler ? 'Confirmer l’annulation' : 'Confirmer la réservation'}
          </button>
        )}
      </footer>
    </Modal>
  )
}
