import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight } from 'lucide-react'
import { bilan, mad } from '../services/encaissementService'

export default function ApercuFinancier({ postes }) {
  const [stats, recevoir] = useState(null)
  useEffect(() => {
    const controle = new AbortController()
    bilan(controle.signal).then(recevoir).catch(() => {
      if (!controle.signal.aborted) recevoir(null)
    })
    return () => controle.abort()
  }, [postes])
  return (
    <>
      <h2>Aperçu financier</h2>
      <div className="panel finance-preview">
        {stats ? <>
          <div><p>Recettes du jour</p><strong>{mad(stats.totalEncaisse)}</strong></div>
          <div><p>Reste à encaisser · toutes dates</p><strong>{mad(stats.resteAEncaisser)}</strong>
            {!!stats.aVerifier && <p>{stats.aVerifier} à vérifier hors total</p>}
          </div>
        </> : <p>Recettes indisponibles</p>}
        <Link className="primary" to="/encaissement">Voir les encaissements <ArrowRight /></Link>
      </div>
    </>
  )
}
