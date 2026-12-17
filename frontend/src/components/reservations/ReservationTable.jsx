import { Eye, Play, Pencil, CircleCheck, CircleX } from 'lucide-react'
import { activites } from '../../utils/postes'
import { jour, horaires, statuts } from '../../utils/reservations'
import { Illustration } from '../common/Activite'

export function Badge({ r }) {
  return (
    <div className="flex gap-1 flex-wrap">
      <span
        className={
          'badge ' + (r.statut === 'ANNULEE' ? 'off' : r.statut === 'EN_ATTENTE' ? 'orange' : '')
        }
      >
        {statuts[r.statut]}
      </span>
      {r.partieDemarree && <span className="badge blue">Partie lancée</span>}
      {r.passee && <span className="badge past">Passée</span>}
    </div>
  )
}

function Action({ icone: Icon, label, agir }) {
  return (
    <button title={label} aria-label={label} onClick={agir}>
      <Icon />
    </button>
  )
}

export default function ReservationTable({ liste, ouvrir }) {
  return (
    <div className="panel resa-list">
      <table>
        <thead>
          <tr>
            {['Client', 'Poste', 'Date', 'Horaires', 'Durée', 'Joueurs', 'Statut', 'Actions'].map(
              (t) => (
                <th key={t}>{t}</th>
              ),
            )}
          </tr>
        </thead>
        <tbody>
          {liste.map((r) => (
            <tr key={r.id}>
              <td>
                <strong>{r.nomClient}</strong>
                <p>{r.telephoneClient}</p>
              </td>
              <td>
                <div className="flex items-center gap-2">
                  <Illustration type={r.typeActivite} />
                  <div>
                    {r.nomPoste}
                    <p>{activites[r.typeActivite]}</p>
                  </div>
                </div>
              </td>
              <td data-label="Date">{jour(r.dateHeureDebut)}</td>
              <td data-label="Horaires">{horaires(r)}</td>
              <td data-label="Durée">{r.dureeMinutes} min</td>
              <td data-label="Joueurs">{r.nombreJoueurs}</td>
              <td>
                <Badge r={r} />
              </td>
              <td>
                <div className="actions">
                  <Action icone={Eye} label="Consulter" agir={() => ouvrir('detail', r)} />
                  {r.demarrable && (
                    <Action
                      icone={Play}
                      label="Démarrer la partie"
                      agir={() => ouvrir('demarrer', r)}
                    />
                  )}
                  {!r.partieDemarree && !r.passee && r.statut !== 'ANNULEE' && (
                    <>
                      <Action icone={Pencil} label="Modifier" agir={() => ouvrir('form', r)} />
                      {r.statut === 'EN_ATTENTE' && (
                        <Action
                          icone={CircleCheck}
                          label="Confirmer"
                          agir={() => ouvrir('confirmer', r)}
                        />
                      )}
                      <Action icone={CircleX} label="Annuler" agir={() => ouvrir('annuler', r)} />
                    </>
                  )}
                </div>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
