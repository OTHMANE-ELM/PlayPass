import { useEffect, useState } from 'react'
import Modal from '../common/Modal'
import { Illustration } from '../common/Activite'
import { activites } from '../../utils/postes'
import { ajouterMinutes, aujourdHui, entier, maintenant, moment } from '../../utils/reservations'
import {
  getDisponibilites,
  createReservation,
  updateReservation,
} from '../../services/reservationService'

const durees = [15, 30, 45, 60, 90, 120]

export default function ReservationModal({ reservation: r, suggestion, recalculer, date, fermer, succes }) {
  const initial = r ?? suggestion
  const [form, setForm] = useState({
    nomClient: r?.nomClient ?? '',
    telephoneClient: r?.telephoneClient ?? '',
    nombreJoueurs: initial?.nombreJoueurs ?? 2,
    typeActivite: initial?.typeActivite ?? 'BILLARD',
    date: initial?.dateHeureDebut.slice(0, 10) ?? (date >= aujourdHui() ? date : aujourdHui()),
    heure: initial?.dateHeureDebut.slice(11, 16) ?? '',
    dureeMinutes: initial?.dureeMinutes ?? 60,
    commentaire: r?.commentaire ?? '',
  })
  const [perso, setPerso] = useState(!!initial && !durees.includes(initial.dureeMinutes))
  const [posteId, choisir] = useState(initial?.posteId)
  const [erreurs, signaler] = useState({})
  const [attente, patienter] = useState(false)
  const [resultat, recevoir] = useState(null)
  const [revision, recharger] = useState(0)
  const { typeActivite, nombreJoueurs, dureeMinutes } = form
  const minute = form.date && form.heure ? form.date + 'T' + form.heure : ''
  // Garder la précision DATETIME(6) si le gérant conserve l’horaire proposé.
  const debut = suggestion?.dateHeureDebut.slice(0, 16) === minute ? suggestion.dateHeureDebut : minute
  const fin = debut && entier(dureeMinutes) ? ajouterMinutes(debut, dureeMinutes) : ''
  const valide = !!fin && entier(nombreJoueurs) && debut >= maintenant()
  const cle = [typeActivite, debut, dureeMinutes, nombreJoueurs, revision].join('/')
  const actuel = valide && resultat?.cle === cle ? resultat : null
  const poste = actuel?.liste?.find((p) => p.disponible && p.posteId === posteId)

  useEffect(() => {
    if (!valide) return
    const controle = new AbortController()
    const timer = setTimeout(async () => {
      try {
        const liste = await getDisponibilites(
          {
            typeActivite,
            dateHeureDebut: debut,
            dureeMinutes,
            nombreJoueurs,
            reservationId: r?.id,
          },
          controle.signal,
        )
        if (controle.signal.aborted) return
        recevoir({ cle, liste })
        choisir((id) => (liste.some((p) => p.posteId === id && p.disponible) ? id : null))
      } catch (e) {
        if (!controle.signal.aborted) recevoir({ cle, erreur: e.message })
      }
    }, 220)
    return () => {
      clearTimeout(timer)
      controle.abort()
    }
  }, [cle, valide, typeActivite, debut, dureeMinutes, nombreJoueurs, r?.id])

  function changer(nom, valeur) {
    setForm({ ...form, [nom]: valeur })
    signaler({ ...erreurs, [nom]: null, general: null, posteId: null, dateHeureDebut: null })
  }
  function champ(nom) {
    return {
      name: nom,
      value: form[nom],
      onChange: (e) => changer(nom, e.target.value),
      'aria-invalid': !!erreurs[nom],
    }
  }

  async function envoyer(e) {
    e.preventDefault()
    if (attente) return
    const erreurs = {}
    if (!form.nomClient.trim()) erreurs.nomClient = 'Le nom du client est obligatoire.'
    const tel = form.telephoneClient.replace(/[\s().-]/g, '')
    if (tel && !/^(0[5-7]\d{8}|\+[1-9]\d{7,14})$/.test(tel))
      erreurs.telephoneClient = 'Exemple : 0612345678 ou +212612345678.'
    if (!entier(nombreJoueurs)) erreurs.nombreJoueurs = 'Indiquez un nombre entier positif.'
    if (!entier(dureeMinutes) || (debut && !fin))
      erreurs.dureeMinutes = 'Saisissez une durée entière positive valide.'
    if (!debut || debut < maintenant())
      erreurs.dateHeureDebut = 'Choisissez une date et une heure à venir.'
    if (!poste) erreurs.posteId = 'Sélectionnez un poste disponible.'
    signaler(erreurs)
    if (Object.keys(erreurs).length) return
    patienter(true)
    const demande = {
      nomClient: form.nomClient.trim(),
      telephoneClient: tel || null,
      nombreJoueurs: +nombreJoueurs,
      posteId,
      dateHeureDebut: debut,
      dureeMinutes: +dureeMinutes,
      commentaire: form.commentaire.trim() || null,
    }
    try {
      const statut = e.nativeEvent.submitter?.value || 'EN_ATTENTE'
      const sauvegarde = r
        ? await updateReservation(r.id, { ...demande, version: r.version })
        : await createReservation({ ...demande, statut })
      succes(
        r
          ? 'Réservation modifiée.'
          : statut === 'CONFIRMEE'
            ? 'Réservation confirmée.'
            : 'Réservation enregistrée en attente.',
        sauvegarde,
      )
    } catch (err) {
      signaler({ ...err.champs, general: err.message })
      recharger((n) => n + 1)
      patienter(false)
    }
  }
  return (
    <Modal titre={r ? 'Modifier la réservation' : 'Nouvelle réservation'} {...{ fermer, attente }}>
      <form className="resa-form" noValidate onSubmit={envoyer}>
        <fieldset disabled={attente}>
          <h4>Informations du client</h4>
          <div className="client-fields">
            <label>
              Nom du client
              <input {...champ('nomClient')} maxLength={120} />
              <em>{erreurs.nomClient}</em>
            </label>
            <label>
              Téléphone (facultatif)
              <input type="tel" {...champ('telephoneClient')} maxLength={24} />
              <em>{erreurs.telephoneClient}</em>
            </label>
            <label>
              Joueurs
              <input type="number" min="1" {...champ('nombreJoueurs')} />
              <em>{erreurs.nombreJoueurs}</em>
            </label>
          </div>
          <h4>Activité</h4>
          <div className="choices">
            {Object.entries(activites).map(([t, nom]) => (
              <button
                type="button"
                key={t}
                aria-pressed={t === typeActivite}
                onClick={() => changer('typeActivite', t)}
              >
                <Illustration type={t} />
                {nom}
              </button>
            ))}
          </div>
          <h4>Créneau horaire</h4>
          <div className="time-fields">
            <label>
              Date
              <input type="date" min={aujourdHui()} {...champ('date')} />
            </label>
            <label>
              Début
              <input type="time" {...champ('heure')} />
            </label>
            <label>
              Durée
              <select
                name="duree"
                value={perso ? 'autre' : dureeMinutes}
                onChange={(e) => {
                  setPerso(e.target.value === 'autre')
                  changer('dureeMinutes', e.target.value === 'autre' ? '' : e.target.value)
                }}
              >
                {durees.map((n) => (
                  <option value={n} key={n}>
                    {n} min
                  </option>
                ))}
                <option value="autre">Personnalisée</option>
              </select>
            </label>
            {perso && (
              <label>
                Minutes
                <input type="number" min="1" {...champ('dureeMinutes')} />
              </label>
            )}
          </div>
          <em>
            {erreurs.dateHeureDebut ||
              (debut && debut < maintenant() && 'Choisissez une date et une heure à venir.')}
          </em>
          <em>{erreurs.dureeMinutes}</em>
          {fin && <p className="mt-2">Fin prévue le {moment(fin)}</p>}
          <h4>Choix du poste</h4>
          <div aria-live="polite">
            {!valide ? (
              <p>Complétez le créneau et le nombre de joueurs pour voir les postes disponibles.</p>
            ) : !actuel ? (
              <p>Vérification des disponibilités…</p>
            ) : actuel.erreur ? (
              <div>
                <em>{actuel.erreur}</em>
                <button type="button" onClick={() => recharger((n) => n + 1)}>
                  Réessayer
                </button>
              </div>
            ) : !actuel.liste.length ? (
              <p>Aucun poste pour cette activité.</p>
            ) : (
              <div className="choices postes-choix">
                {actuel.liste.map((p) => (
                  <button
                    type="button"
                    key={p.posteId}
                    disabled={!p.disponible}
                    aria-pressed={poste?.posteId === p.posteId}
                    onClick={() => {
                      choisir(p.posteId)
                      signaler({ ...erreurs, posteId: null, general: null })
                    }}
                  >
                    <strong>{p.nomPoste}</strong>
                    {p.nombreManettes && (
                      <small>
                        {p.nombreManettes} manette{p.nombreManettes > 1 ? 's' : ''}
                      </small>
                    )}
                    <span>{p.motif || 'Disponible'}</span>
                  </button>
                ))}
              </div>
            )}
          </div>
          <em>{erreurs.posteId}</em>
          <label className="block mt-4">
            Commentaire (facultatif)
            <textarea rows="2" {...champ('commentaire')} maxLength={1000} />
            <em>{erreurs.commentaire}</em>
          </label>
          <div className="recap">
            <strong>
              {form.nomClient || 'Client'} · {activites[typeActivite]} ·{' '}
              {poste?.nomPoste || 'Poste à choisir'}
            </strong>
            <p>
              {fin ? moment(debut) + ' → ' + moment(fin) : 'Créneau à préciser'} ·{' '}
              {dureeMinutes || '—'} min · {nombreJoueurs || '—'} joueur
              {+nombreJoueurs > 1 ? 's' : ''}
            </p>
          </div>
        </fieldset>
        {recalculer && (
          <button type="button" disabled={attente} onClick={recalculer}>Recalculer les propositions</button>
        )}
        <footer>
          <em className="w-full" role="alert">
            {erreurs.general}
          </em>
          <button type="button" disabled={attente} onClick={fermer}>
            Annuler
          </button>
          {!r && (
            <button disabled={attente} value="EN_ATTENTE">
              Enregistrer en attente
            </button>
          )}
          <button className="primary" value="CONFIRMEE" disabled={attente}>
            {attente
              ? 'Enregistrement…'
              : r
                ? 'Enregistrer les modifications'
                : 'Confirmer la réservation'}
          </button>
        </footer>
      </form>
    </Modal>
  )
}
