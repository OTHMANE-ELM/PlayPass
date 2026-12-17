import {
  BarChart, Bar, CartesianGrid, XAxis, YAxis, Tooltip, ResponsiveContainer, PieChart, Pie,
} from 'recharts'
import { Banknote, CreditCard } from 'lucide-react'
import { activites } from '../utils/postes'
import { jour } from '../utils/reservations'
import { mad } from '../services/encaissementService'

const couleurs = { BILLARD: '#58b3ff', BABY_FOOT: '#ffad59', PS5: '#b194ff' }
const style = { backgroundColor: '#10192c', border: '1px solid #435071', borderRadius: 10 }
const infobulle = { contentStyle: style, itemStyle: { color: 'white' }, formatter: mad }

export default function GraphiquesRecettes({ stats, courbes }) {
  const [jours, repartition] = courbes
  const parts = repartition.map((a) => ({ ...a, nom: activites[a.activite], fill: couleurs[a.activite] }))
  return (
    <>
      <div className="cash-charts">
        <article className="panel">
          <h3>Recettes sur sept jours</h3>
          <p>Du {jour(jours[0].date)} au {jour(stats.date)} · MAD</p>
          {jours.some((j) => j.montant > 0) ?
            <div className="cash-plot">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={jours} margin={{ top: 14, right: 0, left: -10, bottom: 0 }}>
                  <defs>
                    <linearGradient id="barres" x1="0" y1="0" x2="0" y2="1">
                      <stop offset="0%" stopColor="#b99aff" />
                      <stop offset="100%" stopColor="#7741e9" />
                    </linearGradient>
                  </defs>
                  <CartesianGrid vertical={false} stroke="#303c54" strokeDasharray="4 5" />
                  <XAxis dataKey="date" tickFormatter={(d) => jour(d).slice(0, 5)} interval={0}
                    tickLine={false} axisLine={false} stroke="#a4b1c8" fontSize={10} />
                  <YAxis tickLine={false} axisLine={false} stroke="#a4b1c8" fontSize={11}
                    tickFormatter={(v) => v.toLocaleString('fr-FR', { notation: 'compact' })} />
                  <Tooltip {...infobulle} labelFormatter={jour} cursor={{ fill: '#ffffff08' }} />
                  <Bar isAnimationActive={false} name="Recettes" dataKey="montant" fill="url(#barres)" maxBarSize={44} radius={[6,6,0,0]} />
                </BarChart>
              </ResponsiveContainer>
            </div> : <p className="cash-zero">Aucune recette sur ces sept jours.</p>}
        </article>
        <article className="panel">
          <h3>Recettes par activité</h3>
          <p>Le {jour(stats.date)} · {mad(stats.totalEncaisse)}</p>
          {stats.totalEncaisse > 0 ?
            <div className="cash-donut">
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie isAnimationActive={false} data={parts.filter((a) => a.montant > 0)} dataKey="montant" nameKey="nom"
                    innerRadius="62%" outerRadius="95%" stroke="#151f33" strokeWidth={3} />
                  <Tooltip {...infobulle} />
                </PieChart>
              </ResponsiveContainer>
            </div> : <p className="cash-zero">Aucun règlement pour cette journée.</p>}
          {parts.map((a) => (
            <div className="cash-key" key={a.nom}>
              <i style={{ backgroundColor: a.fill }} />{a.nom}<strong>{mad(a.montant)}</strong>
            </div>
          ))}
        </article>
      </div>
      <div className="panel cash-breakdown">
        <h3>Règlements du {jour(stats.date)}</h3>
        <span><Banknote />Espèces <strong>{mad(stats.especes)}</strong></span>
        <span><CreditCard />Carte bancaire <strong>{mad(stats.carteBancaire)}</strong></span>
      </div>
    </>
  )
}
