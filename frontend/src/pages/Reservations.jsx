import PartieModal from '../components/parties/PartieModal'
import { useNavigate } from 'react-router-dom'
import { useState, useEffect } from 'react'
import { useSearchParams } from 'react-router-dom'
import {
  CalendarDays,
  CircleCheck,
  Clock3,
  CircleX,
  ChevronLeft,
  ChevronRight,
  Plus,
  Search,
  RotateCcw,
  CalendarPlus,
} from 'lucide-react'
import { aujourdHui, jour, ajouterMinutes, statuts } from '../utils/reservations'
import { activites } from '../utils/postes'
import { getReservations, getReservationStatistiques } from '../services/reservationService'
import Indicateurs from '../components/common/Indicateurs'
import ReservationTable from '../components/reservations/ReservationTable'
import ReservationModal from '../components/reservations/ReservationModal'
import ReservationDetailsModal from '../components/reservations/ReservationDetailsModal'

const defaut = { type: '', poste: '', statut: '', recherche: '' }

export default function Reservations({ postes, charger }) {
  const naviguer = useNavigate()
  const [params, setParams] = useSearchParams()
  const date = params.get('date') || aujourdHui()
  const [filtres, filtrer] = useState(defaut)
  const [action, setAction] = useState(params.has('nouvelle') ? { mode: 'form' } : null)
  const [message, notifier] = useState('')
  const [data, setData] = useState(null)
  const [erreur, signaler] = useState('')
  const [page, paginer] = useState(0)
  const [revision, rafraichir] = useState(0)
  const { type, poste, statut, recherche } = filtres
  function changerDate(d) {
    if (!d) return
    setParams(d === aujourdHui() ? {} : { date: d })
    paginer(0)
  }
  function decaler(n) {
    changerDate(ajouterMinutes(date + 'T00:00', n * 1440).slice(0, 10))
  }
  function champ(nom) {
    return {
      value: filtres[nom],
      onChange: (e) => {
        filtrer({ ...filtres, [nom]: e.target.value, ...(nom === 'type' ? { poste: '' } : {}) })
        paginer(0)
      },
    }
  }
  useEffect(() => {
    const controle = new AbortController()
    const signal = controle.signal
    Promise.all([getReservations({ date }, signal), getReservationStatistiques(date, signal)])
      .then(([liste, stats]) => {
        if (!signal.aborted) {
          setData({ liste, stats, date })
          signaler('')
        }
      })
      .catch((e) => {
        if (!signal.aborted) signaler(e.message)
      })
    return () => controle.abort()
  }, [date, postes, revision])
  useEffect(() => {
    if (!message) return
    const timer = setTimeout(() => notifier(''), 3500)
    return () => clearTimeout(timer)
  }, [message])
  function ouvrir(mode, reservation) {
    setAction({ mode, reservation })
  }
  function fermer() {
    setAction(null)
    if (params.has('nouvelle')) setParams({}, { replace: true })
  }
  function succes(texte, r) {
    fermer()
    if (r) {
      changerDate(r.dateHeureDebut.slice(0, 10))
      filtrer(defaut)
    }
    notifier(texte)
    charger()
  }
  const props = { ...action, succes, fermer, rafraichir: () => rafraichir((n) => n + 1) }
  const rechercheTel = recherche.replace(/[ ().-]/g, '')
  const liste =
    data?.liste.filter(
      (r) =>
        (!type || type === r.typeActivite) &&
        (!poste || +poste === r.posteId) &&
        (!statut || statut === r.statut) &&
        (r.nomClient.toLowerCase().includes(recherche.trim().toLowerCase()) ||
          (rechercheTel && r.telephoneClient?.includes(rechercheTel))),
    ) || []
  const stats = data?.date === date ? data.stats : null
  const derniere = Math.max(0, Math.ceil(liste.length / 12) - 1)
  const index = Math.min(page, derniere)
  const items = [
    [
      CalendarDays,
      date === aujourdHui() ? 'Réservations du jour' : 'Le ' + jour(date),
      stats?.total ?? '—',
      'purple',
    ],
    [CircleCheck, 'Confirmées', stats?.confirmees ?? '—', 'green'],
    [Clock3, 'En attente', stats?.enAttente ?? '—', 'orange'],
    [CircleX, 'Annulées', stats?.annulees ?? '—', 'red'],
  ]
  return (
    <>
      <div className="tools">
        <div className="date-nav">
          <button title="Jour précédent" aria-label="Jour précédent" onClick={() => decaler(-1)}>
            <ChevronLeft />
          </button>
          <input
            aria-label="Date des réservations"
            type="date"
            value={date}
            onChange={(e) => changerDate(e.target.value)}
          />
          <button aria-label="Jour suivant" title="Jour suivant" onClick={() => decaler(1)}>
            <ChevronRight />
          </button>
          <button onClick={() => changerDate(aujourdHui())}>Aujourd’hui</button>
        </div>
        <button className="primary" onClick={() => ouvrir('form')}>
          <Plus />
          Nouvelle réservation
        </button>
      </div>
      <Indicateurs items={items} />
      <div className="resa-filters">
        <label className="search">
          <Search />
          <input
            type="search"
            aria-label="Client ou téléphone"
            placeholder="Client ou téléphone…"
            {...champ('recherche')}
          />
        </label>
        <select aria-label="Activité" {...champ('type')}>
          <option value="">Toutes les activités</option>
          {Object.entries(activites).map(([t, l]) => (
            <option key={t} value={t}>
              {l}
            </option>
          ))}
        </select>
        <select aria-label="Poste" {...champ('poste')}>
          <option value="">Tous les postes</option>
          {postes
            .filter((p) => !type || type === p.type)
            .map((p) => (
              <option key={p.id} value={p.id}>
                {p.nom}
              </option>
            ))}
        </select>
        <select aria-label="Statut" {...champ('statut')}>
          <option value="">Tous les statuts</option>
          {Object.entries(statuts).map(([t, l]) => (
            <option key={t} value={t}>
              {l}
            </option>
          ))}
        </select>
        <button
          title="Réinitialiser les filtres"
          aria-label="Réinitialiser les filtres"
          onClick={() => {
            filtrer(defaut)
            paginer(0)
          }}
        >
          <RotateCcw />
        </button>
      </div>
      {erreur ? (
        <div className="empty panel" role="alert">
          {erreur}
          <button onClick={() => rafraichir((n) => n + 1)}>Réessayer</button>
        </div>
      ) : !stats ? (
        <p className="empty">Chargement des réservations…</p>
      ) : !liste.length ? (
        <div className="panel empty">
          <CalendarPlus />
          {data.liste.length
            ? 'Aucune réservation ne correspond aux filtres.'
            : 'Aucune réservation pour cette journée.'}
        </div>
      ) : (
        <ReservationTable liste={liste.slice(index * 12, index * 12 + 12)} ouvrir={ouvrir} />
      )}
      {derniere > 0 && (
        <div className="heading">
          <button disabled={!index} onClick={() => paginer(index - 1)}>
            Précédent
          </button>
          {index + 1} / {derniere + 1}
          <button disabled={index === derniere} onClick={() => paginer(index + 1)}>
            Suivant
          </button>
        </div>
      )}
      {action &&
        (action.mode === 'demarrer' ? (
          <PartieModal
            {...props}
            succes={() => {
              charger()
              naviguer('/parties')
            }}
          />
        ) : action.mode === 'form' ? (
          <ReservationModal date={date} {...props} />
        ) : (
          <ReservationDetailsModal {...props} />
        ))}
      {message && (
        <div role="status" className="toast">
          <CircleCheck color="#42db98" />
          {message}
        </div>
      )}
    </>
  )
}
