import { useEffect, useState, useCallback, useRef } from 'react'
import { getAllPostes, getStatistiques } from '../services/posteService'

import { useLocation } from 'react-router-dom'
import { getReservations } from '../services/reservationService'
export default function useSalle() {
  const accueil = useLocation().pathname === '/'
  const [salle, setSalle] = useState(null)
  const [erreur, setErreur] = useState('')
  const sequence = useRef(0)

  const charger = useCallback(async () => {
    const numero = ++sequence.current
    setErreur('')
    try {
      const [postes, stats, prochaines] = await Promise.all([
        getAllPostes(),
        accueil ? getStatistiques() : null,
        accueil ? getReservations({ prochaines: true }) : [],
      ])
      if (numero === sequence.current) {
        setSalle({ postes, stats, prochaines })
      }
    } catch (e) {
      if (numero === sequence.current) {
        setErreur(e.message)
      }
    }
  }, [accueil])

  useEffect(() => {
    charger()
    const actualiser = () => {
      if (!document.hidden) charger()
    }
    const canal = window.BroadcastChannel && new BroadcastChannel('playpass-caisse')
    if (canal) canal.onmessage = charger
    const timer = setInterval(actualiser, 15000)
    document.addEventListener('visibilitychange', actualiser)
    return () => {
      canal?.close()
      clearInterval(timer)
      document.removeEventListener('visibilitychange', actualiser)
    }
  }, [charger])

  return { salle, erreur, charger }
}
