import { useEffect, useLayoutEffect, useRef, useState } from 'react'
import {
  CalendarPlus, CheckCircle, ChevronLeft, ChevronRight, Clock3, RefreshCw,
  RotateCcw, Search, TriangleAlert, Wrench, List, Timer, CircleCheck, Play, ArrowRightLeft, CalendarCheck,
} from 'lucide-react'
import { Illustration } from '../components/common/Activite'
import PlanningDetails from '../components/PlanningDetails'
import Modal from '../components/common/Modal'
import { activites } from '../utils/postes'
import { civil } from '../utils/parties'
import { heure, jour } from '../utils/reservations'
import { disponibilites, iso, jourMs, largeur, libelle, pistes, plage, position, preselection } from '../utils/planning'
import { planning } from '../services/planningService'
import '../planning.css'

const heures = Array.from({ length: 24 }, (_, i) => String(i).padStart(2, '0') + ':00')
const types = { EN_COURS: 'Parties en cours', CONFIRMEE: 'Réservations confirmées', TERMINEE: 'Parties terminées',
  TRANSFERT: 'Transferts', DEPASSEMENT: 'Dépassements', ALERTE: 'Fins imminentes', CONFLIT: 'Conflits' }
const legende = { libre: 'Disponible', EN_COURS: 'En cours', CONFIRMEE: 'Réservation confirmée',
  TERMINEE: 'Terminée', TRANSFERT: 'Transfert', DEPASSEMENT: 'Dépassement', panne: 'Hors service' }

function visible(e, filtre) {
  return !filtre || e.statut === filtre || e.type === filtre || (filtre === 'ALERTE' && e.finImminente)
    || (filtre === 'CONFLIT' && e.conflit)
}

function Evenement({ e, base, ouvrir, agenda = false }) {
  const couleur = e.type === 'TRANSFERT' ? 'TRANSFERT' : e.statut
  const titre = [libelle(e), plage(e), e.nomClient, e.precision, e.finImminente && 'Fin imminente'].filter(Boolean).join(' · ')
  const petit = !agenda && e.largeur < 94
  const Icone = e.conflit || couleur === 'DEPASSEMENT' ? TriangleAlert : e.finImminente ? Timer :
    { TRANSFERT: ArrowRightLeft, CONFIRMEE: CalendarCheck, EN_COURS: Play, TERMINEE: CircleCheck }[couleur]
  return (
    <button
      className={'plan-block ' + couleur + (e.conflit ? ' conflict' : '')}
      aria-label={titre} title={titre} onClick={() => ouvrir({ evenement: e })}
      style={agenda ? undefined : { left: position(civil(e.debut),base), width: e.largeur, top: 6 + e.niveau * 54 }}
    >
      {petit ? <><Icone />{e.largeur > 52 && <span>{heure(e.debut)}</span>}</> : <>
        <strong>{e.conflit && '⚠ '}{libelle(e)}{e.nomClient && (agenda || e.largeur > 160) && ' · ' + e.nomClient}</strong>
        <span>{plage(e)}{e.finImminente && (agenda || e.largeur > 195) && <b>Fin imminente</b>}</span>
        {agenda && e.precision && <span>{e.precision}</span>}
      </>}
    </button>
  )
}

function Agenda({ blocs, base, ouvrir, libres = [], reserver, estimation }) {
  const entrees = [...blocs, ...libres.filter(([a,b]) => b-a >= 60000).map(([a,b]) => ({
    debut: iso(a), intervalle: [a,b],
  }))].sort((a,b) => civil(a.debut) - civil(b.debut))
  return (
    <div className="plan-list">
      {!entrees.length && <p>Aucun événement affiché</p>}
      {entrees.map((e,i) => {
        if (!e.intervalle) return <Evenement key={i} e={e} {...{ base, ouvrir }} agenda />
        const [a,b] = e.intervalle
        return <button key={i} className="agenda-free" onClick={() => reserver([a,b],a)}>
          <CalendarPlus /> {estimation ? 'Estimé' : 'Libre'} · {heure(iso(a))} – {b===base+jourMs?'24:00':heure(iso(b))}
        </button>
      })}
    </div>
  )
}

function Ligne({ p, filtre, base, maintenant, ouvrir, signaler }) {
  const { niveaux, blocs } = pistes(p.evenements.filter((e) => visible(e,filtre)))
  const libres = disponibilites(p, base, maintenant)
  const panne = p.etatTechnique === 'HORS_SERVICE'
  const futur = base + jourMs > maintenant
  const estimation = futur && p.estimeeApres && !panne
  const alerte = blocs.some((e) => e.finImminente)
  const conflit = blocs.some((e) => e.conflit)
  function reserver(intervalle, instant) {
    const suggestion = preselection(p,intervalle,instant,maintenant)
    if (!suggestion) return signaler('Ce créneau est trop court. Choisissez une autre heure.')
    ouvrir({ suggestion })
  }
  return (
    <div className="plan-row">
      <button className="plan-name" onClick={() => ouvrir({ liste: p, blocs })} title="Voir les événements du poste">
        <Illustration type={p.typeActivite} />
        <span>
          <strong>{p.nomPoste}</strong>
          {panne && <small className="plan-warn"><Wrench /> Hors service actuellement</small>}
          {p.liberationInconnue && <small className="plan-warn">Dépassement · fin inconnue</small>}
          {conflit && <small className="plan-warn"><TriangleAlert /> Conflit</small>}
          {alerte && <small className="plan-soon"><Timer /> Fin imminente</small>}
          {estimation && <small>Disponibilité estimée</small>}
        </span>
        <List className="plan-more" />
      </button>
      <div className={'plan-track' + (panne && futur ? ' panne' : '')}
        style={{ minHeight: 12 + niveaux * 54 }}>
        {libres.map(([a,b],i) => (
          <button className="plan-free" key={i}
            style={{ left: position(a,base), width: position(b,a) }}
            aria-label={'Réserver ' + p.nomPoste + ' entre ' + heure(iso(a)) + ' et ' + (b===base+jourMs?'24:00':heure(iso(b)))}
            title={estimation ? 'Disponibilité estimée · Réserver' : 'Disponible · Réserver'}
            onClick={(ev) => reserver([a,b],ev.detail === 0 ? a : a + (ev.clientX - ev.currentTarget.getBoundingClientRect().left) * jourMs / largeur)} />
        ))}
        {p.liberationInconnue && <div className="plan-unknown" style={{left: Math.max(0,position(maintenant,base))}} />}
        {p.evenements.filter((e) => !visible(e,filtre)).map((e,i) => (
          <div key={i} className="plan-hidden" title="Événement masqué par le filtre"
            style={{left: position(civil(e.debut),base),width: position(civil(e.fin),civil(e.debut))}} />
        ))}
        {blocs.map((e,i) => <Evenement key={i} {...{e, base, ouvrir}} />)}
      </div>
      <div className="plan-mobile">
        <Agenda {...{ blocs, base, ouvrir, libres, reserver, estimation }} />
      </div>
    </div>
  )
}

export default function Planning({ charger }) {
  const [date, choisir] = useState('')
  const [type, activite] = useState('')
  const [nom, rechercher] = useState('')
  const [filtre, filtrer] = useState('')
  const [data, recevoir] = useState(null)
  const [revision, relancer] = useState(0)
  const [erreur, signaler] = useState('')
  const [notification, notifier] = useState('')
  const [action, ouvrir] = useState(null)
  const [maintenant, horloge] = useState(0)
  const [centrage, recentrer] = useState(0)
  const centre = useRef('')
  const grille = useRef(null)
  const cle = date + '/' + type
  const plan = data?.cle === cle ? data : null
  const jourPlan = plan?.date
  const base = jourPlan ? civil(jourPlan + 'T00:00:00') : 0
  const aujourdhui = iso(maintenant).slice(0,10)
  const courant = jourPlan === aujourdhui
  const actualiser = () => relancer((n) => n+1)

  useEffect(() => {
    let controle
    async function chargerPlan() {
      controle?.abort()
      controle = new AbortController()
      const signal = controle.signal
      try {
        const resultat = await planning(date,type,signal)
        if (signal.aborted) return
        const serveur = civil(resultat.heureServeur)
        recevoir({ ...resultat, cle, serveur, recu: performance.now() })
        horloge(serveur)
        signaler('')
      } catch (e) {
        if (!signal.aborted) signaler(e.message)
      }
    }
    chargerPlan()
    const minuterie = setInterval(chargerPlan,15000)
    return () => { controle.abort(); clearInterval(minuterie) }
  }, [cle,date,type,revision])

  useEffect(() => {
    if (!data) return
    const timer = setInterval(() => horloge(data.serveur + performance.now() - data.recu),1000)
    return () => clearInterval(timer)
  }, [data])

  useLayoutEffect(() => {
    const zone = grille.current
    const cible = jourPlan + '/' + centrage
    if (!zone || !jourPlan || zone.hidden || centre.current === cible) return
    centre.current = cible
    const heureCible = courant ? position(maintenant,base) : 9*144
    zone.scrollLeft = Math.max(0,heureCible - (zone.clientWidth - zone.querySelector('.plan-corner').offsetWidth)*0.35)
  })

  useEffect(() => {
    if (!notification) return
    const timer = setTimeout(() => notifier(''),3000)
    return () => clearTimeout(timer)
  }, [notification])

  function succes(message, resultat) {
    ouvrir(resultat?.statut === 'TERMINEE' ? { paiement: resultat, recap: true } : null)
    if (resultat?.statut !== 'TERMINEE') notifier(message)
    actualiser()
    charger()
  }
  function aller(delta) {
    const suivant = iso(base + delta*jourMs).slice(0,10)
    if (suivant >= '1000-01-01' && suivant <= '9998-12-31') choisir(suivant)
  }
  function retour() {
    choisir('')
    recentrer((n) => n+1)
  }
  const lignes = plan?.postes.filter((p) => p.nomPoste.toLowerCase().includes(nom.trim().toLowerCase())
    && (!filtre || p.evenements.some((e) => visible(e,filtre)))) ?? []
  return (
    <div className="planning">
      <div className="tools">
        <div className="date-nav">
          <button aria-label="Jour précédent" disabled={!plan} onClick={() => aller(-1)}><ChevronLeft /></button>
          <input aria-label="Date du planning" type="date" min="1000-01-01" max="9998-12-31"
            value={date || jourPlan || ''} onChange={(e) => choisir(e.target.value)} />
          <button aria-label="Jour suivant" disabled={!plan} onClick={() => aller(1)}><ChevronRight /></button>
          <button onClick={retour}>Aujourd’hui</button>
        </div>
        <div className="plan-buttons">
          <button onClick={retour}><Clock3 />Maintenant</button>
          <button onClick={actualiser}><RefreshCw />Actualiser</button>
          <button className="primary" onClick={() => ouvrir({})}><CalendarPlus />Nouvelle réservation</button>
        </div>
      </div>
      <div className="plan-filters">
        <label><Search /><input aria-label="Nom du poste" placeholder="Rechercher un poste" type="search" value={nom} onChange={(e) => rechercher(e.target.value)} /></label>
        <select aria-label="Activité" value={type} onChange={(e) => activite(e.target.value)}>
          <option value="">Toutes les activités</option>
          {Object.entries(activites).map(([k,v]) => <option key={k} value={k}>{v}</option>)}
        </select>
        <select aria-label="Type d’événement" value={filtre} onChange={(e) => filtrer(e.target.value)}>
          <option value="">Tous les événements</option>
          {Object.entries(types).map(([k,v]) => <option key={k} value={k}>{v}</option>)}
        </select>
        <button onClick={() => { rechercher(''); filtrer(''); activite('') }}><RotateCcw />Réinitialiser les filtres</button>
      </div>
      <div className="plan-legend">
        {Object.entries(legende).map(([k,v]) => <span key={k} className={k}><i />{v}</span>)}
        <span className="plan-soon"><Timer />Fin imminente</span>
        {filtre && <span>Hachures · événements masqués</span>}
      </div>
      {erreur && <div role="alert" className="tools"><em>{erreur}</em><button onClick={actualiser}>Réessayer</button></div>}
      {plan && <p className="plan-caption">{jour(jourPlan)} · {lignes.length} poste{lignes.length > 1 ? 's' : ''} · {courant && 'Maintenant ' + heure(iso(maintenant)) + ' · '}Heure de Casablanca</p>}
      {!plan && !erreur && <p className="empty">Chargement du planning…</p>}
      {plan && !lignes.length && <div className="panel empty">Aucun poste ne correspond à cette sélection.</div>}
      <div ref={grille} className="plan-scroll panel" hidden={!lignes.length}>
        <div className="plan-canvas" style={{'--jour': largeur + 'px'}}>
          <div className="plan-hours">
            <div className="plan-corner">Postes de jeu</div>
            <div className="plan-scale">
              {heures.map((h) => <span key={h}>{h}</span>)}
              {courant && <b style={{left:Math.max(26,Math.min(largeur-26,position(maintenant,base)))}}>{heure(iso(maintenant))}</b>}
            </div>
          </div>
          {Object.entries(activites).map(([k,v]) => {
            const groupe = lignes.filter((p) => p.typeActivite === k)
            return groupe.length > 0 && (
              <section key={k}>
                <h3><span>{v} · {groupe.length}</span></h3>
                {groupe.map((p) => <Ligne key={p.posteId} {...{p, base, maintenant, filtre, ouvrir, signaler: notifier}} />)}
              </section>
            )
          })}
          {courant && <div className="plan-now" style={{left:'calc(var(--noms) + '+position(maintenant,base)+'px)'}} />}
        </div>
      </div>
      {action?.liste ? <Modal titre={action.liste.nomPoste} fermer={() => ouvrir(null)}>
        <Agenda blocs={action.blocs} {...{ base, ouvrir }} />
      </Modal> : action && <PlanningDetails {...{action, maintenant, ouvrir, succes, actualiser}} datePlan={jourPlan} />}
      {notification && <div role="status" className="toast"><CheckCircle />{notification}</div>}
    </div>
  )
}
