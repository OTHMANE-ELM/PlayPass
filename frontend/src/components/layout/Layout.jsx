import { useEffect, useState } from 'react'
import { NavLink, useLocation } from 'react-router-dom'
import {
  Gamepad2,
  LayoutDashboard,
  Monitor,
  CalendarCheck,
  Timer,
  CalendarDays,
  Wallet,
  UserRound,
  Menu,
  X,
  Clock3,
} from 'lucide-react'

function Horloge() {
  const [date, setDate] = useState(new Date())
  useEffect(() => {
    const id = setInterval(() => setDate(new Date()), 1000)
    return () => clearInterval(id)
  }, [])
  return (
    <div className="clock">
      <span>
        <CalendarDays />
        {date.toLocaleDateString('fr-FR', { timeZone: 'Africa/Casablanca', dateStyle: 'full' })}
      </span>
      <span>
        <Clock3 />
        {date.toLocaleTimeString('fr-FR', { timeZone: 'Africa/Casablanca', timeStyle: 'short' })}
      </span>
    </div>
  )
}

export default function Layout({ children }) {
  const [ouvert, ouvrir] = useState(false)
  const planning = useLocation().pathname === '/planning'
  const caisse = useLocation().pathname === '/encaissement'
  const jeux = useLocation().pathname === '/parties'
  const resa = useLocation().pathname === '/reservations'
  const gestion = useLocation().pathname === '/postes'
  return (
    <>
      {ouvert && (
        <button className="overlay" aria-label="Fermer le menu" onClick={() => ouvrir(false)} />
      )}
      <aside className={ouvert ? 'visible' : ''}>
        <div className="brand">
          <b>
            <Gamepad2 />
          </b>
          <strong>
            Play<span>Pass</span>
          </strong>
          <button className="mobile" aria-label="Fermer" onClick={() => ouvrir(false)}>
            <X />
          </button>
        </div>
        <nav onClick={() => ouvrir(false)}>
          <small>Menu principal</small>
          <NavLink to="/">
            <LayoutDashboard />
            Tableau de bord
          </NavLink>
          <NavLink to="/postes">
            <Monitor />
            Postes de jeu
          </NavLink>
          <NavLink to="/reservations">
            <CalendarCheck />
            Réservations
          </NavLink>
          <NavLink to="/parties">
            <Timer />
            Parties en cours
          </NavLink>
          <NavLink to="/planning">
            <CalendarDays />
            Planning
          </NavLink>
          <NavLink to="/encaissement">
            <Wallet />
            Encaissement
          </NavLink>
        </nav>
        <div className="profile">
          <b>
            <UserRound />
          </b>
          <div>
            Gérant<p>Espace gérant</p>
          </div>
        </div>
      </aside>
      <main>
        <header>
          <button className="mobile" aria-label="Menu" onClick={() => ouvrir(true)}>
            <Menu />
          </button>
          <div>
            <h1>
              {planning ? 'Planning de la salle' : caisse ? 'Encaissement' : jeux
                ? 'Parties en cours'
                : resa
                  ? 'Gestion des réservations'
                  : gestion
                    ? 'Gestion des postes'
                    : 'Tableau de bord'}
            </h1>
            <p>
              {planning ? 'Visualisez les disponibilités et organisez votre journée.' : caisse ? 'Gérez les règlements et suivez les recettes de votre salle.' : jeux
                ? 'Suivez les temps de jeu et consultez les parties terminées.'
                : resa
                  ? 'Planifiez et suivez les réservations de votre salle de jeux.'
                  : gestion
                    ? 'Gérez les équipements de votre salle de jeux.'
                    : 'Vue d’ensemble de votre salle de jeux.'}
            </p>
          </div>
          <div className="info">
            <Horloge />
          </div>
        </header>
        <section className="content">{children}</section>
      </main>
    </>
  )
}
