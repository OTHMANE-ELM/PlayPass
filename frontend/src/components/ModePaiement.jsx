import { Banknote, CreditCard } from 'lucide-react'
import { modes } from '../services/encaissementService'

export default function ModePaiement({ mode, choisir, attente }) {
  return (
    <fieldset disabled={attente}>
      <legend>Mode de paiement</legend>
      <div className="choices">
        {Object.entries(modes).map(([id, label]) => (
          <button key={id} aria-pressed={mode === id} onClick={() => choisir(id)}>
            {id === 'ESPECES' ? <Banknote /> : <CreditCard />}{label}
          </button>
        ))}
      </div>
      {mode === 'CARTE_BANCAIRE' && <p>Confirmez uniquement si le paiement a été reçu sur votre terminal.</p>}
    </fieldset>
  )
}
