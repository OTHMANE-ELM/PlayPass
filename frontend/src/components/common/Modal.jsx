import { useEffect, useRef } from 'react'
import { X } from 'lucide-react'

export default function Modal({ titre, fermer, attente, children }) {
  const ref = useRef(null)
  useEffect(() => {
    const dialog = ref.current
    dialog.showModal()
    return () => dialog.close()
  }, [])
  return (
    <dialog
      ref={ref}
      aria-labelledby="titre"
      onCancel={(e) => {
        e.preventDefault()
        if (!attente) fermer()
      }}
    >
      <div className="flex items-center justify-between mb-5">
        <h2 id="titre">{titre}</h2>
        <button aria-label="Fermer" disabled={attente} onClick={fermer}>
          <X />
        </button>
      </div>
      {children}
    </dialog>
  )
}
