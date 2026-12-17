import { useEffect, useState } from 'react'
import { Search, Plus, Pencil, Trash2, Power, CheckCircle, CircleAlert } from 'lucide-react'
import { activites, normaliser, prix } from '../utils/postes'
import { updateEtatPoste } from '../services/posteService'
import { Illustration, Statut } from '../components/common/Activite'
import PosteModal from '../components/postes/PosteModal'

export default function Postes({ postes, charger }) {
  const [type, setType] = useState('')
  const [etat, setEtat] = useState('')
  const [recherche, chercher] = useState('')
  const [action, ouvrir] = useState(null)
  const [message, notifier] = useState(null)
  const [attente, patienter] = useState(false)
  const occupes = postes.filter((p) => p.statut === 'OCCUPE').length
  const liste = postes.filter(
    (p) =>
      (!type || p.type === type) &&
      (!etat || p.statut === etat) &&
      p.nom.toLowerCase().includes(normaliser(recherche).toLowerCase()),
  )

  useEffect(() => {
    if (!message) return
    const id = setTimeout(() => notifier(null), 3500)
    return () => clearTimeout(id)
  }, [message])

  function succes(texte) {
    ouvrir(null)
    notifier({ texte })
    return charger()
  }

  async function basculer(p) {
    patienter(true)
    try {
      await updateEtatPoste(p.id, p.etatTechnique === 'EN_SERVICE' ? 'HORS_SERVICE' : 'EN_SERVICE')
      await succes(
        p.etatTechnique === 'EN_SERVICE' ? 'Poste mis hors service.' : 'Poste remis en service.',
      )
    } catch (e) {
      notifier({ texte: e.message, erreur: true })
    } finally {
      patienter(false)
    }
  }

  return (
    <>
      <div className="tools">
        <label className="search">
          <Search />
          <input
            type="search"
            aria-label="Recherche"
            placeholder="Rechercher un poste…"
            value={recherche}
            onChange={(e) => chercher(e.target.value)}
          />
        </label>
        <button className="primary" onClick={() => ouvrir({})}>
          <Plus />
          Ajouter un poste
        </button>
      </div>
      <div className="tools">
        <div className="tabs">
          {Object.entries({ '': 'Tous', ...activites, PS5: 'PS5' }).map(([t, label]) => (
            <button key={t} aria-pressed={type === t} onClick={() => setType(t)}>
              {label}
            </button>
          ))}
        </div>
        <span className="badge blue">
          {occupes} poste{occupes > 1 ? 's' : ''} occupé{occupes > 1 ? 's' : ''}
        </span>
        <select
          aria-label="Filtrer par état"
          value={etat}
          onChange={(e) => setEtat(e.target.value)}
        >
          <option value="">Tous les états</option>
          <option value="LIBRE">Disponible</option>
          <option value="OCCUPE">Occupé</option>
          <option value="RESERVE">Réservé</option>
          <option value="HORS_SERVICE">Hors service</option>
        </select>
      </div>
      <div className="cards">
        {liste.map((p) => (
          <article key={p.id} className={'panel card ' + p.type}>
            <div className="flex items-center gap-3">
              <Illustration type={p.type} />
              <div>
                <h3>{p.nom}</h3>
                <p>{activites[p.type]}</p>
              </div>
            </div>
            <div className="flex flex-wrap items-center gap-2 justify-between mt-4">
              <div>
                <strong>{prix(p.tarifHoraire)} MAD</strong> / heure
              </div>
              <Statut poste={p} />
            </div>
            {p.type === 'PS5' && (
              <p className="mt-2">
                {p.nombreManettes} manette{p.nombreManettes > 1 ? 's' : ''}
              </p>
            )}
            <footer>
              <button onClick={() => ouvrir({ poste: p })}>
                <Pencil />
                Modifier
              </button>
              <button disabled={attente} onClick={() => basculer(p)}>
                <Power />
                {p.etatTechnique === 'EN_SERVICE' ? 'Mettre hors service' : 'Remettre en service'}
              </button>
              <button
                title="Supprimer"
                aria-label="Supprimer"
                onClick={() => ouvrir({ poste: p, suppression: true })}
              >
                <Trash2 />
              </button>
            </footer>
          </article>
        ))}
      </div>
      {!liste.length && (
        <p className="empty panel">
          {postes.length ? 'Aucun poste ne correspond à ces filtres.' : 'Aucun poste enregistré.'}
        </p>
      )}
      {action && <PosteModal {...{ postes, action, succes }} fermer={() => ouvrir(null)} />}
      {message && (
        <div role="status" className="toast">
          {message.erreur ? <CircleAlert color="#ff7676" /> : <CheckCircle color="#42db98" />}
          {message.texte}
        </div>
      )}
    </>
  )
}
