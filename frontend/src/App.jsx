import Planning from './pages/Planning'
import Encaissement from './pages/Encaissement'
import Parties from './pages/Parties'
import Reservations from './pages/Reservations'
import { Routes, Route, Navigate } from 'react-router-dom'
import { LoaderCircle, RefreshCw } from 'lucide-react'
import Layout from './components/layout/Layout'
import Dashboard from './pages/Dashboard'
import Postes from './pages/Postes'
import useSalle from './hooks/useSalle'

export default function App() {
  const { salle, erreur, charger } = useSalle()
  return (
    <Layout>
      {erreur && !salle ? (
        <div className="panel empty" role="alert">
          <p>{erreur}</p>
          <button className="primary" onClick={charger}>
            <RefreshCw />
            Réessayer
          </button>
        </div>
      ) : !salle ? (
        <div className="empty">
          <LoaderCircle className="animate-spin" />
          Chargement des postes…
        </div>
      ) : (
        <>
          {erreur && (
            <div className="tools" role="alert">
              <em>{erreur}</em>
              <button onClick={charger}>Réessayer</button>
            </div>
          )}
          <Routes>
            <Route path="/" element={<Dashboard charger={charger} {...salle} />} />
            <Route path="/postes" element={<Postes postes={salle.postes} charger={charger} />} />
            <Route
              path="/reservations"
              element={<Reservations postes={salle.postes} charger={charger} />}
            />
            <Route path="/planning" element={<Planning charger={charger} />} />
            <Route path="/encaissement" element={<Encaissement postes={salle.postes} />} />
            <Route path="/parties" element={<Parties postes={salle.postes} charger={charger} />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </>
      )}
    </Layout>
  )
}
