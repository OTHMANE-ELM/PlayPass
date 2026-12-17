import { useEffect, useState } from 'react'
import Modal from './common/Modal'
import { Illustration } from './common/Activite'
import ReservationModal from './reservations/ReservationModal'
import ReservationDetailsModal from './reservations/ReservationDetailsModal'
import PartieModal from './parties/PartieModal'
import ActionsPartie from './parties/ActionsPartie'
import DecisionModal from './parties/DecisionModal'
import ReglementModal from './ReglementModal'
import { detailPlanning } from '../services/planningService'
import { civil, chrono, dureeReelle } from '../utils/parties'
import { mad } from '../services/encaissementService'
import { jour } from '../utils/reservations'
import { libelle, plage } from '../utils/planning'

const date = (valeur) => jour(valeur) + ' · ' + valeur.slice(11, 19)

function Detail({ evenement, fermer, ouvrir, maintenant, actualiser, succes }) {
  const [fiche, recevoir] = useState(null)
  const [erreur, signaler] = useState('')
  useEffect(() => {
    const controle = new AbortController()
    detailPlanning(evenement, controle.signal)
      .then((r) => { if (!controle.signal.aborted) recevoir(r) })
      .catch((e) => { if (!controle.signal.aborted) signaler(e.message) })
    return () => controle.abort()
  }, [evenement])
  if (!fiche) return <Modal titre="Détails" fermer={fermer}>
    {erreur ? <em role="alert">{erreur}</em> : <p>Chargement…</p>}
  </Modal>
  if (evenement.type === 'RESERVATION') return (
    <ReservationDetailsModal reservation={fiche} mode="detail" {...{ fermer, succes, ouvrir }}
      rafraichir={actualiser} />
  )
  const p = fiche
  const active = p.statut === 'EN_COURS'
  const ecart = civil(p.finPrevue) - maintenant
  return (
    <Modal titre={active ? 'Partie en cours' : 'Partie terminée'} fermer={fermer}>
      <div className="receipt">
        <div className="flex items-center gap-3">
          <Illustration type={p.activite} />
          <div><h3>{p.nomPoste}</h3><p>{p.nomClient || 'Sans réservation'} · {p.nombreJoueurs} joueur{p.nombreJoueurs > 1 ? 's' : ''}</p></div>
        </div>
        {evenement.precision && <p>{libelle(evenement)} · {plage(evenement)} · {evenement.precision}</p>}
        <dl>
          <div><dt>Début réel</dt><dd>{date(p.debutReel)}</dd></div>
          <div><dt>Fin prévue</dt><dd>{date(p.finPrevue)}</dd></div>
          {active ? <div>
            <dt>{ecart < 0 ? 'Dépassement' : 'Temps restant'}</dt>
            <dd className={ecart < 0 ? 'text-red-300' : ''}>{chrono(Math.ceil(Math.abs(ecart) / 1000))}</dd>
          </div> : <>
            <div><dt>Fin réelle</dt><dd>{date(p.finReelle)}</dd></div>
            <div><dt>Durée jouée</dt><dd>{dureeReelle(p.dureeReelleSecondes)}</dd></div>
            <div><dt>Tarif horaire</dt><dd>{mad(p.tarifHoraire)}</dd></div>
            <div><dt>Montant</dt><dd>{mad(p.montant)}</dd></div>
            <div><dt>Règlement</dt><dd>{p.statutPaiement === 'PAYE' ? 'Payé' : 'En attente'}</dd></div>
          </>}
        </dl>
      </div>
      {active && <p className="mb-3">Les transferts disponibles sont proposés lors de la prolongation.</p>}
      <ActionsPartie {...{ p, maintenant, ouvrir }} />
      {!active && p.statutPaiement === 'EN_ATTENTE' && p.montant != null &&
        <button className="primary w-full" onClick={() => ouvrir({ paiement: p })}>Encaisser</button>}
    </Modal>
  )
}

export default function PlanningDetails({ action, datePlan, maintenant, ouvrir, actualiser, succes }) {
  const fermer = () => ouvrir(null)
  const commun = { fermer, succes }
  if (action.evenement) return <Detail {...{ ...commun, ouvrir, maintenant, actualiser }} evenement={action.evenement} />
  if (action.paiement) return <ReglementModal {...commun} partie={action.paiement} recap={action.recap} actualiser={actualiser} />
  if (action.mode === 'annuler' && action.reservation) return (
    <ReservationDetailsModal {...action} {...commun} rafraichir={actualiser} />
  )
  if (action.mode === 'demarrer') return <PartieModal reservation={action.reservation} {...commun} />
  if (action.partie && action.mode) return <DecisionModal {...action} {...commun} actualiser={actualiser} />
  if (action.partie) return <PartieModal partie={action.partie} {...commun} />
  return <ReservationModal {...commun} date={datePlan} suggestion={action.suggestion} reservation={action.reservation} />
}
