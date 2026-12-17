export default function Indicateurs({ items }) {
  return (
    <div className={items.length === 5 ? 'trio quatre cinq' : 'trio quatre'}>
      {items.map(([Icon, label, nombre, couleur]) => (
        <article key={label} className={'panel metric ' + couleur}>
          <b className="icon">
            <Icon />
          </b>
          <div>
            <p>{label}</p>
            <strong>{nombre}</strong>
          </div>
        </article>
      ))}
    </div>
  )
}
