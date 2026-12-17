import { useEffect, useState, lazy, Suspense } from 'react'
import { Wallet, Clock3, CircleCheck, CircleAlert, Download, CheckCircle, RotateCcw } from 'lucide-react'
import Indicateurs from '../components/common/Indicateurs'
import ReglementGroupeModal from '../components/ReglementGroupeModal'
import ReglementModal from '../components/ReglementModal'
import { activites } from '../utils/postes'
import { aujourdHui, jour } from '../utils/reservations'
import { dureeReelle } from '../utils/parties'
import { bilan, impayes, historique, graphiques, exporter, mad, modes } from '../services/encaissementService'

const Graphiques = lazy(() => import('../components/GraphiquesRecettes'))
const onglets = ['En attente', 'Historique', 'Statistiques']
const initial = { dateDebut: '', dateFin: '', activite: '', posteId: '', modePaiement: '', nomClient: '', reference: '' }
const parametres = (filtres) => Object.fromEntries(Object.entries(filtres).filter(([, v]) => v))
const horodatage = (date) => date ? jour(date) + ' · ' + date.slice(11, 19) : 'À vérifier'

function Filtres({ filtres, modifier, postes, telecharger, bloque }) {
  const champ = (name) => ({
    name, value: filtres[name], onChange: (e) => modifier({ ...filtres, [name]: e.target.value }),
  })
  return (
    <div className="panel cash-filters">
      <label>Du<input type="date" {...champ('dateDebut')} /></label>
      <label>Au<input type="date" {...champ('dateFin')} /></label>
      <label>Activité<select {...champ('activite')}>
        <option value="">Toutes</option>
        {Object.entries(activites).map(([id, nom]) => <option key={id} value={id}>{nom}</option>)}
      </select></label>
      <label>Poste<select {...champ('posteId')}>
        <option value="">Tous</option>
        {postes.map((p) => <option key={p.id} value={p.id}>{p.nom}</option>)}
      </select></label>
      <label>Mode de paiement<select {...champ('modePaiement')}>
        <option value="">Tous</option>
        {Object.entries(modes).map(([id, nom]) => <option key={id} value={id}>{nom}</option>)}
      </select></label>
      <label>Nom du client<input type="search" placeholder="Rechercher…" {...champ('nomClient')} /></label>
      <label>Référence<input type="search" placeholder="PP-…" {...champ('reference')} /></label>
      <div className="flex gap-2 items-center flex-wrap">
        <button aria-label="Réinitialiser les filtres" title="Réinitialiser les filtres" onClick={() => modifier(initial)}><RotateCcw /></button>
        <button className="primary" disabled={bloque} onClick={telecharger}><Download />Exporter en CSV</button>
      </div>
    </div>
  )
}

function Tableau({ lignes, paye, ouvrir }) {
  const titres = paye
    ? ['Référence', 'Poste', 'Activité', 'Paiement', 'Durée', 'Mode', 'Montant', 'Statut', 'Action']
    : ['Poste', 'Activité', 'Client', 'Clôture', 'Durée réelle', 'Tarif horaire', 'Montant dû', 'Action']
  if (!lignes.length) return (
    <div className="panel empty"><Wallet />{paye ? 'Aucun règlement pour cette recherche.' : 'Aucune partie en attente de paiement.'}</div>
  )
  return (
    <div className="panel resa-list cash-table">
      <table>
        <thead><tr>{titres.map((t) => <th key={t}>{t}</th>)}</tr></thead>
        <tbody>{lignes.map((p) => (
          <tr key={p.partieId}>
            {paye && <td data-label="Référence"><small>{p.reference}</small></td>}
            <td data-label="Poste"><strong>{p.nomPoste}</strong>{paye && p.nomClient && <p>{p.nomClient}</p>}</td>
            <td data-label="Activité">{activites[p.activite]}</td>
            {!paye && <td data-label="Client">{p.nomClient || '—'}</td>}
            <td data-label={paye ? 'Paiement' : 'Clôture'}>{horodatage(paye ? p.datePaiement : p.finReelle)}</td>
            <td data-label="Durée réelle">{p.dureeReelleSecondes == null ? 'À vérifier' : dureeReelle(p.dureeReelleSecondes)}</td>
            <td data-label={paye ? 'Mode' : 'Tarif horaire'}>{paye ? modes[p.modePaiement] : mad(p.tarifHoraire)}</td>
            <td data-label={paye ? 'Montant' : 'Montant dû'}><strong>{mad(p.montant)}</strong></td>
            {paye && <td data-label="Statut"><span className="badge">Payé</span></td>}
            <td><button className={paye ? 'cash-link' : 'primary'} disabled={p.montant == null}
              onClick={() => ouvrir(p)}>{paye ? 'Consulter' : 'Encaisser'}</button></td>
          </tr>
        ))}</tbody>
      </table>
    </div>
  )
}

export default function Encaissement({ postes }) {
  const [onglet, changer] = useState(0)
  const [filtres, modifier] = useState(initial)
  const [date, choisir] = useState('')
  const [stats, setStats] = useState(null)
  const [donnees, recevoir] = useState(null)
  const [erreur, signaler] = useState('')
  const [revision, relancer] = useState(0)
  const [selection, ouvrir] = useState(null)
  const [groupe, ouvrirGroupe] = useState(null)
  const [notification, notifier] = useState('')
  const [exportation, patienter] = useState(false)
  const [erreurExport, setErreurExport] = useState('')
  const actualiser = () => relancer((v) => v + 1)
  const cle = JSON.stringify([onglet, filtres, date])
  const actuel = donnees?.cle === cle ? donnees : null
  const duJour = onglet === 0 && actuel && !erreur
    ? actuel.lignes.filter(p => p.montant != null && p.finReelle?.slice(0,10) === actuel.selectionJour.date)
    : []

  function actualiserGroupe(message) {
    ouvrirGroupe(null)
    recevoir(null)
    actualiser()
    if (message) {
      notifier(message)
      if (window.BroadcastChannel) {
        const canal = new BroadcastChannel('playpass-caisse')
        canal.postMessage('encaissement')
        canal.close()
      }
    }
  }

  useEffect(() => {
    const controle = new AbortController()
    const signal = controle.signal
    const timer = setTimeout(async () => {
      try {
        const courant = await bilan(signal)
        if (signal.aborted) return
        setStats(courant)
        const jourChoisi = date || courant.date
        const lignes = onglet === 0 ? await impayes(signal)
          : onglet === 1 ? await historique(parametres(filtres), signal) : null
        const courbes = onglet === 2 ? await graphiques(jourChoisi, signal) : null
        const selectionJour = onglet === 2 && jourChoisi !== courant.date ? await bilan(signal, jourChoisi) : courant
        if (!signal.aborted) {
          recevoir({ cle, lignes, courbes, selectionJour })
          signaler('')
        }
      } catch (e) {
        if (!signal.aborted) signaler(e.message)
      }
    }, onglet === 1 ? 230 : 0)
    return () => { clearTimeout(timer); controle.abort() }
  }, [cle, onglet, filtres, date, postes, revision])

  useEffect(() => {
    if (!notification) return
    const timer = setTimeout(() => notifier(''), 3500)
    return () => clearTimeout(timer)
  }, [notification])

  async function telecharger() {
    patienter(true)
    setErreurExport('')
    try { await exporter(parametres(filtres)) }
    catch { setErreurExport('Export impossible. Vérifiez la connexion et réessayez.') }
    finally { patienter(false) }
  }

  return (
    <div className="cash">
      {stats && <>
        <Indicateurs items={[
          [Wallet, 'Recettes du jour', mad(stats.totalEncaisse), 'green'],
          [Clock3, 'Reste à encaisser', mad(stats.resteAEncaisser), 'orange'],
          [CircleCheck, 'Parties réglées aujourd’hui', stats.partiesPayees, 'purple'],
          [CircleAlert, 'Parties impayées', stats.partiesImpayees, 'red'],
        ]} />
        <p className="cash-scope">Les impayés et le reste à encaisser couvrent toutes les dates.
          {!!stats.aVerifier && <em> {stats.aVerifier} partie(s) à vérifier, hors montant total.</em>}
        </p>
      </>}
      <div className="tools">
        <div className="tabs">
          {onglets.map((nom,i) => <button key={nom} aria-pressed={onglet === i} onClick={() => changer(i)}>{nom}</button>)}
        </div>
        {onglet === 0 && (
          <button className="primary cash-group" disabled={!duJour.length}
            onClick={() => ouvrirGroupe({ lignes: duJour, date: actuel.selectionJour.date })}>
            <Wallet />Tout encaisser aujourd'hui
          </button>
        )}
        {onglet === 2 && <label className="flex items-center gap-3">Journée
          <input type="date" max={aujourdHui()} value={date || stats?.date || aujourdHui()} onChange={(e) => choisir(e.target.value)} />
        </label>}
      </div>
      {onglet === 1 && <>
        <Filtres {...{ filtres, modifier, postes, telecharger }} bloque={exportation || !!erreur || !actuel?.lignes?.length} />
        {erreurExport && <em role="alert">{erreurExport}</em>}
      </>}
      {erreur ? <div className="panel empty" role="alert">{erreur}<button onClick={actualiser}>Réessayer</button></div>
        : !actuel ? <p className="empty">Chargement…</p>
        : onglet === 2 ? <Suspense fallback={<p>Chargement des graphiques…</p>}>
          <Graphiques stats={actuel.selectionJour} courbes={actuel.courbes} />
        </Suspense>
        : <Tableau lignes={actuel.lignes} paye={onglet === 1} ouvrir={ouvrir} />}
      {groupe && <ReglementGroupeModal {...groupe} fermer={() => ouvrirGroupe(null)}
        succes={actualiserGroupe} actualiser={() => actualiserGroupe()} />}
      {selection && <ReglementModal partie={selection} actualiser={actualiser} fermer={() => ouvrir(null)}
        succes={(message) => { ouvrir(null); notifier(message); actualiser() }} />}
      {notification && <div role="status" className="toast"><CheckCircle color="#42db98" />{notification}</div>}
    </div>
  )
}
