import ApercuFinancier from '../components/ApercuFinancier'
import AccueilGroupe from '../components/AccueilGroupe'
import Indicateurs from '../components/common/Indicateurs'
import { jour, horaires } from '../utils/reservations'
import { Link } from 'react-router-dom'
import { ArrowRight, Monitor, Timer, CalendarCheck, Plus, CircleCheck, Wrench } from 'lucide-react'
import { Illustration, Icone, Statut } from '../components/common/Activite'
import { activites, libre } from '../utils/postes'

const cles = { BILLARD: 'billards', BABY_FOOT: 'babyFoots', PS5: 'ps5' }

export default function Dashboard({ stats, postes, prochaines, charger }) {
  if (!stats) return <p className="empty">Chargement du tableau de bord…</p>
  const indicateurs = [
    [Monitor, 'Total des postes', stats.total, 'purple'],
    [CircleCheck, 'Postes disponibles', stats.libres, 'green'],
    [Timer, 'Postes occupés', stats.occupes, 'blue'],
    [CalendarCheck, 'Postes réservés', stats.reserves, 'orange'],
    [Wrench, 'Postes hors service', stats.horsService, 'red'],
  ]
  return (
    <>
      <Indicateurs items={indicateurs} />
      <h2 className="activities-title">Accueil et activités</h2>
      <div className="activities-grid">
        <AccueilGroupe postes={postes} charger={charger} />
        {Object.entries(activites).map(([type, label]) => {
          const total = stats[cles[type]]
          const dispos = postes.filter((p) => p.type === type && libre(p)).length
          return (
            <article className={'panel activity ' + type} key={type}>
              <div className="activity-copy">
                <h3>{label}</h3>
                <div className="activity-count">
                  <strong>{total}</strong> poste{total > 1 ? 's' : ''}
                </div>
                <span className="dot">
                  {dispos} disponible{dispos > 1 ? 's' : ''}
                </span>
              </div>
              <Illustration type={type} />
            </article>
          )
        })}
      </div>
      <div className="heading">
        <h2>État de la salle</h2>
        <Link to="/postes" className="primary">
          Gérer les postes <ArrowRight />
        </Link>
      </div>
      <div className="overview">
        {postes.map((p) => (
          <article className="panel mini" key={p.id}>
            <Icone type={p.type} />
            <div>
              <h4>{p.nom}</h4>
              <Statut poste={p} />
            </div>
          </article>
        ))}
      </div>
      {!postes.length && <p>Aucun poste enregistré.</p>}
      <ApercuFinancier postes={postes} />
      <div className="heading">
        <h2>Prochaines réservations</h2>
        <div className="flex flex-wrap gap-4">
          <Link to="/reservations">
            Voir les réservations
            <ArrowRight />
          </Link>
          <Link className="primary" to="/reservations?nouvelle=1">
            <Plus />
            Nouvelle réservation
          </Link>
        </div>
      </div>
      <div className="panel upcoming">
        {prochaines.length ? (
          prochaines.map((r) => (
            <Link key={r.id} to={'/reservations?date=' + r.dateHeureDebut.slice(0, 10)}>
              <Icone type={r.typeActivite} />
              <div>
                <strong>{r.nomClient}</strong>
                <p>
                  {r.nomPoste} · {activites[r.typeActivite]}
                </p>
              </div>
              <div className="ml-auto text-right">
                {jour(r.dateHeureDebut)}
                <p>{horaires(r)}</p>
              </div>
            </Link>
          ))
        ) : (
          <p className="p-6">Aucune réservation confirmée à venir.</p>
        )}
      </div>
    </>
  )
}
