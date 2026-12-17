import { useState } from 'react'
import { ArrowRight, Search, Play, CalendarPlus } from 'lucide-react'
import accueil from '../assets/accueil-groupe.webp'
import { api } from '../api/client'
import { activites } from '../utils/postes'
import { entier, heure, horaires, jour } from '../utils/reservations'
import Modal from './common/Modal'
import { Illustration } from './common/Activite'
import PartieModal from './parties/PartieModal'
import ReservationModal from './reservations/ReservationModal'

function Proposition({ option, ouvrir, principale }) {
  const { attenteMinutes, nomPoste, dateHeureDebut, dureeMinutes, estimee } = option
  const futur = attenteMinutes > 0
  return (
    <article className="recap grid gap-2">
      <strong>
        {nomPoste} {futur ? 'à ' + heure(dateHeureDebut) : 'maintenant'} —{' '}
        {futur ? attenteMinutes + ' min d’attente' : dureeMinutes + ' min'}
      </strong>
      <p>{activites[option.typeActivite]} · {jour(dateHeureDebut)} · {horaires(option)}</p>
      {estimee && <strong>Disponibilité estimée</strong>}
      {principale && (
        <p>Puis {principale.nomPoste} à {heure(principale.dateHeureDebut)}. Réservation séparée.</p>
      )}
      <button type="button" className={principale ? 'rounded-lg border border-violet-400/50 py-2' : 'primary'} onClick={() => ouvrir(option)}>
        {futur ? <CalendarPlus /> : <Play />}
        {futur ? 'Préparer une réservation' : 'Démarrer une partie'}
      </button>
    </article>
  )
}

export default function AccueilGroupe({ postes, charger }) {
  const [ouvert, afficher] = useState(false)
  const [type, setType] = useState('BILLARD')
  const [joueurs, setJoueurs] = useState(2)
  const [minutes, setMinutes] = useState(60)
  const [resultat, recevoir] = useState(null)
  const [choix, choisir] = useState(null)
  const [attente, patienter] = useState(false)
  const [erreur, signaler] = useState('')
  const [message, notifier] = useState('')

  function reset() {
    recevoir(null)
    signaler('')
    notifier('')
  }

  async function rechercher() {
    if (attente) return
    choisir(null)
    reset()
    if (!entier(joueurs) || !entier(minutes))
      return signaler('Le nombre de joueurs et la durée doivent être des entiers positifs.')
    patienter(true)
    try {
      const params = { typeActivite: type, nombreJoueurs: +joueurs, dureeMinutes: +minutes }
      const reponse = await api.get('/suggestions', { params })
      recevoir(reponse)
      charger()
    } catch (e) {
      signaler(e.message)
    } finally {
      patienter(false)
    }
  }

  function succes(texte) {
    charger()
    notifier(texte)
    choisir(null)
    // La seconde action reste indépendante et sera revérifiée dans son formulaire.
    recevoir(choix === resultat.alternative
      ? { ...resultat, alternative: null }
      : resultat.alternative
        ? { ...resultat, principale: null }
        : null)
  }

  const props = choix && {
    suggestion: { ...choix, nombreJoueurs: +joueurs },
    fermer: () => choisir(null),
    recalculer: rechercher,
    succes,
  }

  const { principale, alternative, horizonHeures } = resultat ?? {}
  return (
    <>
      <button
        type="button"
        className="panel activity accueil-card"
        aria-haspopup="dialog"
        aria-labelledby="accueil-titre"
        aria-describedby="accueil-description"
        onClick={() => { reset(); afficher(true) }}
      >
        <span className="activity-copy">
          <span id="accueil-titre">Accueillir un groupe</span>
          <span id="accueil-description">
            Trouver un poste <ArrowRight aria-hidden="true" />
          </span>
        </span>
        <img src={accueil} alt="" />
      </button>
      {choix && (choix.attenteMinutes
        ? <ReservationModal {...props} />
        : <PartieModal {...props} postes={postes} />)}
      {ouvert && !choix && (
        <Modal titre="Accueillir un groupe" fermer={() => afficher(false)} attente={attente}>
          <form noValidate onSubmit={(e) => { e.preventDefault(); rechercher() }}>
            <fieldset className="grid gap-4 min-w-0" disabled={attente}>
              <div className="choices">
                {Object.entries(activites).map(([t, nom]) => (
                  <button className="game-choice" key={t} type="button" aria-pressed={type === t}
                    onClick={() => { reset(); setType(t) }}>
                    <Illustration type={t} />{nom}
                  </button>
                ))}
              </div>
              <div className="grid grid-cols-2 gap-3">
                <label>Joueurs
                  <input type="number" min="1" name="joueurs" value={joueurs}
                    onChange={(e) => { reset(); setJoueurs(e.target.value) }} />
                </label>
                <label>Durée (minutes)
                  <input type="number" min="1" name="minutes" value={minutes}
                    onChange={(e) => { reset(); setMinutes(e.target.value) }} />
                </label>
              </div>
              <button className={resultat ? '' : 'primary'}>
                <Search />{attente ? 'Recherche…' : resultat ? 'Recalculer les propositions' : 'Rechercher'}
              </button>
            </fieldset>
          </form>
          <div aria-live="polite" className="mt-3">
            {erreur && <em role="alert">{erreur}</em>}
            {message && <strong role="status">{message}</strong>}
            {resultat && !principale && !alternative && (
              <p>{horizonHeures === 1 ? 'Aucun créneau compatible dans la prochaine heure'
                : 'Aucun créneau compatible dans les prochaines ' + horizonHeures + ' heures'}</p>
            )}
            {principale && <Proposition option={principale} ouvrir={choisir} />}
            {alternative && (
              <>
                <h4>Pendant l’attente</h4>
                <Proposition option={alternative} ouvrir={choisir} principale={principale} />
              </>
            )}
            {(principale || alternative) && <p>La disponibilité sera revérifiée à la validation.</p>}
          </div>
        </Modal>
      )}
    </>
  )
}
