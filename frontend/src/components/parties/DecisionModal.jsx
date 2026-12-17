import { useEffect, useState } from 'react'
import { ArrowRightLeft, Clock3, Check, RefreshCw } from 'lucide-react'
import Modal from '../common/Modal'
import {
  propositions,
  decider,
  traiterTransfert,
  journal,
} from '../../services/prolongationService'
import { entier, jour } from '../../utils/reservations'
import { horaire } from '../../utils/parties'

const titres = {
  PROLONGER: 'Prolonger la partie',
  REPORTER: 'Reporter la décision',
  TERMINER: 'Terminer à l’heure prévue',
  effectuer: 'Effectuer le transfert',
  annuler: 'Annuler le transfert',
  journal: 'Journal des décisions',
}
const libelles = {
  REPORTER: 'Décision reportée',
  TERMINER: 'Fin maintenue',
  PROLONGER: 'Prolongation sur place',
  TRANSFERT_PREVU: 'Transfert prévu',
  TRANSFERT_ANNULE: 'Transfert annulé',
  TRANSFERT_EFFECTUE: 'Transfert effectué',
}
const date = (iso) => jour(iso) + ' à ' + iso.slice(11, 19)
const plage = (o) => date(o.debut) + ' → ' + horaire(o.fin, o.debut)

function Journal({ id }) {
  const [lignes, setLignes] = useState(null)
  const [erreur, signaler] = useState('')
  useEffect(() => {
    const controller = new AbortController()
    journal(id, controller.signal)
      .then(setLignes)
      .catch((e) => {
        if (!controller.signal.aborted) signaler(e.message)
      })
    return () => controller.abort()
  }, [id])
  if (erreur) return <em role="alert">{erreur}</em>
  if (!lignes) return <p>Chargement…</p>
  return (
    <div className="decision-list">
      {lignes.map((d) => (
        <article key={d.id}>
          <strong>{libelles[d.type]}</strong>
          <p>
            {date(d.decideLe)} · {d.source}
            {d.source !== d.destination ? ' → ' + d.destination : ''}
          </p>
          <p>Fin initiale · {date(d.finInitiale)}</p>
          {d.debut && (
            <p>
              {plage(d)} · {d.minutesDemandees} min demandées
            </p>
          )}
          {d.traiteLe && (
            <p>
              {d.type === 'TRANSFERT_ANNULE' ? 'Annulé' : 'Effectué'} le {date(d.traiteLe)}
            </p>
          )}
        </article>
      ))}
    </div>
  )
}

export default function DecisionModal({ partie: p, mode, fermer, succes, actualiser }) {
  const [minutes, setMinutes] = useState(30)
  const [resultat, recevoir] = useState(null)
  const [selection, choisir] = useState(null)
  const [erreur, signaler] = useState('')
  const [attente, patienter] = useState(false)
  const prolonger = mode === 'PROLONGER'
  const transfert = mode === 'effectuer' || mode === 'annuler'
  async function calculer(e) {
    e.preventDefault()
    if (attente) return
    choisir(null)
    recevoir(null)
    if (!entier(minutes)) return signaler('Saisissez un nombre entier de minutes supérieur à zéro.')
    signaler('')
    patienter(true)
    try {
      recevoir(await propositions(p.id, +minutes))
    } catch (err) {
      signaler(err.message)
    } finally {
      patienter(false)
    }
  }
  async function confirmer() {
    if (attente || (prolonger && !selection)) return
    patienter(true)
    signaler('')
    try {
      const reponse = transfert
        ? await traiterTransfert(p.id, p.decision.id, mode)
        : await decider(
            p.id,
            prolonger
              ? {
                  choix: mode,
                  revision: resultat.revision,
                  minutesDemandees: resultat.minutesDemandees,
                  posteId: selection.posteId,
                  minutes: selection.minutes,
                }
              : { choix: mode, revision: p.revision },
          )
      succes(libelles[reponse.decision.type] + '.', reponse)
    } catch (err) {
      signaler(err.message)
      choisir(null)
      recevoir(null)
      patienter(false)
      actualiser()
    }
  }
  return (
    <Modal titre={titres[mode]} {...{ fermer, attente }}>
      <div className="decision">
        <h3>
          {p.nomPoste} · {p.nombreJoueurs} joueur{p.nombreJoueurs > 1 ? 's' : ''}
        </h3>
        {mode === 'journal' ? <Journal id={p.id} /> : <p>Fin prévue le {date(p.finPrevue)}</p>}
        {prolonger && (
          <>
            <form noValidate onSubmit={calculer}>
              <label>
                Minutes supplémentaires
                <input
                  type="number"
                  min="1"
                  name="supplement"
                  value={minutes}
                  disabled={attente}
                  onChange={(e) => {
                    setMinutes(e.target.value)
                    recevoir(null)
                    choisir(null)
                    signaler('')
                  }}
                />
              </label>
              <button className="primary" disabled={attente}>
                <RefreshCw />
                {resultat || erreur ? 'Recalculer' : 'Calculer'}
              </button>
            </form>
            {resultat && (
              <>
                <p aria-live="polite">
                  <strong>{resultat.minutesSurPlace} min sur place</strong> sur{' '}
                  {resultat.minutesDemandees} demandées. {resultat.motif}
                </p>
                <div className="decision-options">
                  {resultat.options.map((o) => (
                    <button
                      key={o.posteId}
                      disabled={attente}
                      aria-pressed={selection?.posteId === o.posteId}
                      onClick={() => choisir(o)}
                    >
                      {o.surPlace ? <Clock3 /> : <ArrowRightLeft />}
                      <div>
                        <strong>{o.nomPoste}</strong> · {o.surPlace ? 'Sur place' : 'Transfert'}
                        <p>{plage(o)}</p>
                      </div>
                      <strong>+{o.minutes} min</strong>
                    </button>
                  ))}
                </div>
                {resultat.minutesSurPlace < resultat.minutesDemandees &&
                  !resultat.options.some((o) => !o.surPlace) && (
                    <p>Aucun autre poste compatible ne couvre toute la durée demandée.</p>
                  )}
                {selection && (
                  <div className="recap">
                    <strong>
                      {selection.surPlace
                        ? 'Prolongation sur place'
                        : 'Transfert prévu vers ' + selection.nomPoste}{' '}
                      · {selection.minutes} min
                    </strong>
                    <p>{plage(selection)}</p>
                    {!selection.surPlace && (
                      <p>Le groupe reste sur {p.nomPoste} jusqu’à l’exécution du transfert.</p>
                    )}
                  </div>
                )}
              </>
            )}
          </>
        )}
        {mode === 'REPORTER' && (
          <p>
            La fin et la disponibilité resteront inchangées. Vous pourrez reprendre la décision
            depuis la carte.
          </p>
        )}
        {mode === 'TERMINER' && (
          <p>L’heure de fin sera maintenue. Vous devrez clôturer la partie manuellement.</p>
        )}
        {transfert && (
          <div className="recap">
            <strong>
              {p.nomPoste} → {p.decision.destination}
            </strong>
            <p>{plage(p.decision)}</p>
            <p>
              {mode === 'effectuer'
                ? 'Le groupe changera de poste maintenant. La fin validée ne sera pas décalée.'
                : 'Le créneau de destination sera libéré. La partie restera sur son poste actuel.'}
            </p>
          </div>
        )}
        <em role="alert">{erreur}</em>
      </div>
      <footer>
        <button disabled={attente} onClick={fermer}>
          Retour
        </button>
        {mode !== 'journal' && (
          <button
            className={mode === 'annuler' ? 'danger' : 'primary'}
            disabled={attente || (prolonger && !selection)}
            onClick={confirmer}
          >
            <Check />
            {attente ? 'Traitement…' : 'Confirmer'}
          </button>
        )}
      </footer>
    </Modal>
  )
}
