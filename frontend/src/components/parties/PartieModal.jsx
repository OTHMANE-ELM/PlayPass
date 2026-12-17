import { useState } from 'react'
import { Play, Square } from 'lucide-react'
import Modal from '../common/Modal'
import { Illustration } from '../common/Activite'
import { activites, libre } from '../../utils/postes'
import { entier, moment } from '../../utils/reservations'
import { demarrerPartie, demarrerReservation, cloturerPartie } from '../../services/partieService'

export default function PartieModal({ postes = [], suggestion, recalculer, reservation, partie, fermer, succes }) {
  const [type, setType] = useState(suggestion?.typeActivite ?? 'BILLARD')
  const [choix, choisir] = useState(suggestion?.posteId ?? null)
  const [joueurs, setJoueurs] = useState(suggestion?.nombreJoueurs ?? 2)
  const [minutes, setMinutes] = useState(suggestion?.dureeMinutes ?? 30)
  const [attente, patienter] = useState(false)
  const [erreur, signaler] = useState('')
  const titre = partie
    ? 'Clôturer la partie'
    : reservation
      ? 'Démarrer la partie'
      : 'Nouvelle partie'
  const motif = (p) => {
    if (!libre(p))
      return { OCCUPE: 'Occupé', HORS_SERVICE: 'Hors service', RESERVE: 'Réservé' }[p.statut]
    if (type === 'PS5' && +joueurs > p.nombreManettes) return 'Manettes insuffisantes'
    return ''
  }
  const liste = postes.filter((p) => p.type === type)
  const poste = liste.find((p) => p.id === choix && !motif(p))
  async function envoyer(e) {
    e.preventDefault()
    if (attente) return
    if (!reservation && !partie) {
      if (!entier(minutes) || !entier(joueurs))
        return signaler('La durée et le nombre de joueurs doivent être des entiers positifs.')
      if (!poste) return signaler('Choisissez un poste disponible.')
    }
    patienter(true)
    signaler('')
    try {
      if (partie) return succes('Partie clôturée.', await cloturerPartie(partie.id))
      else if (reservation) await demarrerReservation(reservation.id)
      else
        await demarrerPartie({ posteId: poste.id, nombreJoueurs: +joueurs, dureeMinutes: +minutes })
      succes('Partie démarrée.')
    } catch (e) {
      signaler(e.message)
      patienter(false)
    }
  }
  return (
    <Modal {...{ titre, fermer, attente }}>
      <form onSubmit={envoyer} noValidate>
        {partie ? (
          <p>
            Clôturer maintenant la partie sur <strong>{partie.nomPoste}</strong> commencée le{' '}
            {moment(partie.debutReel)} ? La durée réelle sera enregistrée dans l’historique.{' '}
            {partie.decision?.type === 'TRANSFERT_PREVU' && 'Le transfert prévu sera annulé.'}
          </p>
        ) : reservation ? (
          <>
            <strong>
              {reservation.nomClient} · {reservation.nomPoste}
            </strong>
            <p className="mt-2">
              {reservation.nombreJoueurs} joueur{reservation.nombreJoueurs > 1 ? 's' : ''} · Fin
              prévue le {moment(reservation.dateHeureFin)}
            </p>
            <p className="mt-2">
              La partie commencera maintenant et conservera la fin prévue de la réservation.
            </p>
          </>
        ) : (
          <fieldset disabled={attente} className="grid gap-4 min-w-0">
            <div className="choices">
              {Object.entries(activites).map(([t, nom]) => (
                <button
                  type="button"
                  key={t}
                  className="game-choice"
                  aria-pressed={type === t}
                  onClick={() => {
                    setType(t)
                    choisir(null)
                    signaler('')
                  }}
                >
                  <Illustration type={t} />
                  {nom}
                </button>
              ))}
            </div>
            <div className="grid grid-cols-2 gap-3">
              <label>
                Joueurs
                <input
                  type="number"
                  name="joueurs"
                  min="1"
                  value={joueurs}
                  onChange={(e) => {
                    setJoueurs(e.target.value)
                    signaler('')
                  }}
                />
              </label>
              <label>
                Durée (minutes)
                <input
                  type="number"
                  min="1"
                  name="minutes"
                  value={minutes}
                  onChange={(e) => {
                    setMinutes(e.target.value)
                    signaler('')
                  }}
                />
              </label>
            </div>
            <div className="tabs game-times">
              {[15, 30, 45, 60, 90, 120].map((n) => (
                <button
                  type="button"
                  key={n}
                  aria-pressed={+minutes === n}
                  onClick={() => {
                    setMinutes(n)
                    signaler('')
                  }}
                >
                  {n}
                </button>
              ))}
            </div>
            <h4>Choix du poste</h4>
            {!liste.length && <p>Aucun poste pour cette activité.</p>}
            <div className="choices postes-choix">
              {liste.map((p) => (
                <button
                  key={p.id}
                  type="button"
                  disabled={!!motif(p)}
                  aria-pressed={poste?.id === p.id}
                  onClick={() => {
                    choisir(p.id)
                    signaler('')
                  }}
                >
                  <strong>{p.nom}</strong>
                  {p.nombreManettes && (
                    <small>
                      {p.nombreManettes} manette{p.nombreManettes > 1 ? 's' : ''}
                    </small>
                  )}
                  <span>{motif(p) || 'Disponible'}</span>
                </button>
              ))}
            </div>
            <p>Le serveur vérifiera les réservations sur toute la durée avant de démarrer.</p>
          </fieldset>
        )}
        <em role="alert" className="mt-3">
          {erreur}
        </em>
        {recalculer && (
          <button type="button" disabled={attente} onClick={recalculer}>Recalculer les propositions</button>
        )}
        <footer>
          <button type="button" disabled={attente} onClick={fermer}>
            Retour
          </button>
          <button className={partie ? 'danger' : 'primary'} disabled={attente}>
            {partie ? <Square /> : <Play />}
            {attente ? 'Traitement…' : partie ? 'Confirmer la clôture' : 'Démarrer la partie'}
          </button>
        </footer>
      </form>
    </Modal>
  )
}
