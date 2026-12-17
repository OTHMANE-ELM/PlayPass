import ReglementModal from '../components/ReglementModal'
import { mad } from '../services/encaissementService'
import ActionsPartie from '../components/parties/ActionsPartie'
import DecisionModal from '../components/parties/DecisionModal'
import { useEffect, useState } from 'react'
import { Plus, Timer, History, Users, TriangleAlert, CheckCircle, RefreshCw } from 'lucide-react'
import { Link } from 'react-router-dom'
import { Illustration } from '../components/common/Activite'
import PartieModal from '../components/parties/PartieModal'
import { activites } from '../utils/postes'
import { jour } from '../utils/reservations'
import { chrono, civil, dureeReelle, horaire } from '../utils/parties'
import { getParties } from '../services/partieService'

function Carte({ p, maintenant, ouvrir }) {
  const active = p.statut === 'EN_COURS'
  const ecart = civil(p.finPrevue) - maintenant
  const retard = active && ecart < 0
  const alerte = active && ecart > 0 && ecart <= 300000
  return (
    <article className="panel game">
      <div className="flex items-center gap-3">
        <Illustration type={p.activite} />
        <div>
          <h3>{p.nomPoste}</h3>
          <p>
            {activites[p.activite]} · {p.nomClient || 'Sans réservation'}
          </p>
        </div>
      </div>
      <div className="flex justify-between items-center gap-2 flex-wrap">
        <span className="flex gap-2 items-center">
          <Users />
          {p.nombreJoueurs} joueur{p.nombreJoueurs > 1 ? 's' : ''}
        </span>
        {active ? (
          <span className={'badge ' + (retard ? 'off' : alerte ? 'orange' : 'blue')}>
            {retard
              ? 'Dépassement'
              : alerte
                ? 'Fin imminente'
                : ecart === 0
                  ? 'Fin prévue atteinte'
                  : 'En cours'}
          </span>
        ) : (
          <span className="badge past">Terminée</span>
        )}
      </div>
      <div className={'game-clock ' + (retard ? 'late' : alerte ? 'soon' : '')}>
        <p>{active ? (retard ? 'Dépassement' : 'Temps restant') : 'Durée réelle'}</p>
        <strong>
          {active
            ? (retard ? '+ ' : '') + chrono(Math.abs(Math.ceil(ecart / 1000)))
            : dureeReelle(p.dureeReelleSecondes)}
        </strong>
      </div>
      <dl>
        <div>
          <dt>Début réel</dt>
          <dd>
            {jour(p.debutReel)} · {horaire(p.debutReel, p.debutReel)}
          </dd>
        </div>
        <div>
          <dt>Fin prévue</dt>
          <dd>{horaire(p.finPrevue, p.debutReel)}</dd>
        </div>
        {!active && (
          <div>
            <dt>Fin réelle</dt>
            <dd>{horaire(p.finReelle, p.debutReel)}</dd>
          </div>
        )}
      </dl>
      {p.conflitReservation && (
        <Link role="alert" className="game-conflict" to="/reservations">
          <TriangleAlert />
          Un créneau réservé a commencé sur ce poste. Voir les réservations
        </Link>
      )}
      {!active && (
        <div className="cash-game">
          <strong>{mad(p.montant)}</strong>
          {p.statutPaiement === 'PAYE' ? <span className="badge">Payé</span> : <>
            <span className="badge orange">En attente</span>
            <button className="primary" disabled={p.montant == null} onClick={() => ouvrir({ paiement: p })}>
              Encaisser
            </button>
          </>}
        </div>
      )}
      <ActionsPartie {...{ p, maintenant, ouvrir }} />
    </article>
  )
}

export default function Parties({ postes, charger }) {
  const [historique, setHistorique] = useState(false)
  const [donnees, recevoir] = useState(null)
  const [erreur, signaler] = useState('')
  const [revision, relancer] = useState(0)
  const [action, ouvrir] = useState(null)
  const [notification, notifier] = useState('')
  const [maintenant, heure] = useState(0)
  const statut = historique ? 'TERMINEE' : 'EN_COURS'
  useEffect(() => {
    const controle = new AbortController()
    signaler('')
    getParties(statut, controle.signal)
      .then((liste) => {
        if (controle.signal.aborted) return
        const serveur = liste.length ? civil(liste[0].heureServeur) : 0
        heure(serveur)
        recevoir({ liste, statut, serveur, reception: performance.now() })
      })
      .catch((e) => {
        if (!controle.signal.aborted) signaler(e.message)
      })
    return () => controle.abort()
  }, [statut, postes, revision])

  useEffect(() => {
    if (!donnees?.liste.length || historique || donnees.statut !== statut) return
    // Aucun décompte stocké. Le temps écoulé est mesuré depuis la réponse du serveur.
    const timer = setInterval(
      () => heure(donnees.serveur + performance.now() - donnees.reception),
      1000,
    )
    return () => clearInterval(timer)
  }, [donnees, historique, statut])
  useEffect(() => {
    if (!notification) return
    const timer = setTimeout(() => notifier(''), 3200)
    return () => clearTimeout(timer)
  }, [notification])
  function succes(message, partie) {
    if (partie?.statut === 'TERMINEE') {
      ouvrir({ paiement: partie, recap: true })
      relancer((n) => n + 1)
      charger()
      return
    }
    if (partie && donnees) {
      const serveur = civil(partie.heureServeur)
      heure(serveur)
      recevoir({
        ...donnees,
        serveur,
        reception: performance.now(),
        liste: donnees.liste.map((p) => (p.id === partie.id ? partie : p)),
      })
    }
    ouvrir(null)
    notifier(message)
    setHistorique(false)
    charger()
  }
  const liste = donnees?.statut === statut ? donnees.liste : null
  return (
    <>
      <div className="tools">
        <div className="tabs">
          <button aria-pressed={!historique} onClick={() => setHistorique(false)}>
            <Timer />
            En cours {!historique && liste ? '(' + liste.length + ')' : ''}
          </button>
          <button aria-pressed={historique} onClick={() => setHistorique(true)}>
            <History />
            Historique
          </button>
        </div>
        <button className="primary" onClick={() => ouvrir({})}>
          <Plus />
          Nouvelle partie
        </button>
      </div>
      {erreur ? (
        <div className="panel empty" role="alert">
          {erreur}
          <button onClick={() => relancer((n) => n + 1)}>
            <RefreshCw />
            Réessayer
          </button>
        </div>
      ) : !liste ? (
        <p className="empty">Chargement des parties…</p>
      ) : !liste.length ? (
        <div className="panel empty game-empty">
          <b className="icon">{historique ? <History /> : <Timer />}</b>
          <h3>{historique ? 'Aucune partie terminée' : 'Aucune partie en cours'}</h3>
          {!historique && <Link to="/reservations">Voir les réservations</Link>}
        </div>
      ) : (
        <div className="cards">
          {liste.map((p) => (
            <Carte key={p.id} {...{ p, maintenant, ouvrir }} />
          ))}
        </div>
      )}
      {action?.paiement ? (
        <ReglementModal
          partie={action.paiement}
          recap={action.recap}
          fermer={() => ouvrir(null)}
          actualiser={() => relancer((n) => n + 1)}
          succes={(message) => {
            ouvrir(null)
            notifier(message)
            relancer((n) => n + 1)
            charger()
          }}
        />
      ) : action?.mode ? (
        <DecisionModal
          {...action}
          fermer={() => ouvrir(null)}
          succes={succes}
          actualiser={charger}
        />
      ) : (
        action && (
          <PartieModal
            postes={postes}
            partie={action.partie}
            fermer={() => ouvrir(null)}
            succes={succes}
          />
        )
      )}
      {notification && (
        <div role="status" className="toast">
          <CheckCircle color="#42db98" />
          {notification}
        </div>
      )}
    </>
  )
}
