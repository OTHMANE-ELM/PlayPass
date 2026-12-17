import { ArrowRightLeft, History, TimerReset, Square } from 'lucide-react'
import { chrono, civil, horaire } from '../../utils/parties'
import { jour } from '../../utils/reservations'

export default function ActionsPartie({ p, maintenant, ouvrir }) {
  const d = p.decision
  const active = p.statut === 'EN_COURS'
  const prevu = d?.type === 'TRANSFERT_PREVU'
  const expire = prevu && maintenant >= civil(d.fin)
  const arrive = prevu && maintenant >= civil(d.debut)
  const restant = civil(p.finPrevue) - maintenant
  const choix = restant > 0 && restant <= 300000
  const action = (mode) => ouvrir({ partie: p, mode })
  return (
    <div className="game-actions">
      {active &&
        (prevu && !expire ? (
          <div className="transfer-plan">
            <strong>
              <ArrowRightLeft />
              Vers {d.destination}
            </strong>
            <p>
              {jour(d.debut)} · {horaire(d.debut, d.debut)} → {horaire(d.fin, d.debut)}
            </p>
            {arrive && (
              <>
                <p>
                  Temps restant à destination ·{' '}
                  {chrono(Math.ceil((civil(d.fin) - maintenant) / 1000))}
                </p>
                <button className="primary" onClick={() => action('effectuer')}>
                  Effectuer le transfert
                </button>
              </>
            )}
            <button onClick={() => action('annuler')}>Annuler le transfert</button>
          </div>
        ) : (
          <>
            {expire && <em>Transfert expiré. Demandez une nouvelle proposition.</em>}
            {d?.type === 'TERMINER' && <p>Fin maintenue · Clôture manuelle</p>}
            {d?.type === 'REPORTER' && <p>Décision reportée</p>}
            {d?.type === 'TRANSFERT_EFFECTUE' && (
              <p>
                Transférée depuis {d.source} à {horaire(d.traiteLe, d.traiteLe)}
              </p>
            )}
            {choix && (
              <div className="end-actions">
                {d?.type !== 'TERMINER' && (
                  <button onClick={() => action('TERMINER')}>Terminer à l’heure prévue</button>
                )}
                {d?.type !== 'REPORTER' && (
                  <button onClick={() => action('REPORTER')}>Reporter la décision</button>
                )}
              </div>
            )}
          </>
        ))}
      {active && (
        <div className="game-buttons">
          {(!prevu || expire) && (
            <button className="primary" onClick={() => action('PROLONGER')}>
              <TimerReset />
              Prolonger
            </button>
          )}
          <button className="stop-game" onClick={() => ouvrir({ partie: p })}>
            <Square />
            Clôturer la partie
          </button>
        </div>
      )}
      {d && (
        <button className="journal-link" onClick={() => action('journal')}>
          <History />
          Journal des décisions
        </button>
      )}
    </div>
  )
}
