import billard from '../../assets/BILLARD.svg'
import baby from '../../assets/BABY_FOOT.svg'
import ps5 from '../../assets/PS5.svg'
import { Gamepad2, Table2 } from 'lucide-react'
import { libre } from '../../utils/postes'

const images = { BILLARD: billard, BABY_FOOT: baby, PS5: ps5 }

export function Illustration({ type }) {
  return <img src={images[type]} alt="" />
}

export function Icone({ type }) {
  return (
    <b className={'icon ' + type}>
      {type === 'PS5' ? (
        <Gamepad2 />
      ) : type === 'BABY_FOOT' ? (
        <Table2 />
      ) : (
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8">
          <circle cx="12" cy="12" r="10" />
          <circle cx="12" cy="9" r="2.6" />
          <ellipse cx="12" cy="14.6" rx="3.3" ry="3" />
        </svg>
      )}
    </b>
  )
}

export function Statut({ poste }) {
  if (poste.statut === 'OCCUPE') return <span className="badge blue">Occupé</span>
  if (poste.statut === 'RESERVE') return <span className="badge orange">Réservé</span>
  return (
    <span className={libre(poste) ? 'badge' : 'badge off'}>
      {libre(poste) ? 'Disponible' : 'Hors service'}
    </span>
  )
}
