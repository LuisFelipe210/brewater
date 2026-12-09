import {
  Actions, ActionsButton, ActionsGroup, ActionsLabel, Block, Button, Icon, Link, List, ListItem, Navbar, NavRight, Page,
} from 'framework7-react'
import { useLayoutEffect, useMemo, useRef, useState } from 'react'
import { type Evaluation, VERDICTS } from '../domain/evaluator'
import { fmt } from '../domain/format'
import { melhorDiluicao, melhorMistura, percentual, precisaMineralizar } from '../domain/improvements'
import type { WaterLabel } from '../model'
import { clearChanged, openEditor, ranking, useApp } from '../state'
import { pickPhoto } from './pick'
import { Chart } from './Chart'
import { ScoreTile } from './common'
import { ANIMATE, atraso, rise } from './motion'

/**
 * Entrada da lista, como o EntradaHome do Android: cada água anima uma vez por abertura do app. As
 * que já existiam sobem em escalonado; uma água nova, cadastrada depois, entra na hora, sem herdar atraso.
 * O atraso fica guardado para a linha não repetir a entrada quando a lista renderiza de novo.
 */
const entradaHome = new Map<string, number>()
const PASSO_LISTA_MS = 55
const ATRASO_LISTA = 3 // depois do gráfico e da legenda
function atrasoDaLinha(id: string, i: number, primeiraCarga: boolean) {
  let a = entradaHome.get(id)
  if (a == null) {
    a = primeiraCarga ? atraso(ATRASO_LISTA + Math.min(i, 8), 0, PASSO_LISTA_MS) : 0
    entradaHome.set(id, a)
  }
  return a
}

export function Home(props: { f7router?: { navigate: (url: string) => void } }) {
  const waters = useApp((s) => s.waters)
  const evals = useApp((s) => s.evals)
  const loaded = useApp((s) => s.loaded)
  const changed = useApp((s) => s.changed)
  const [adding, setAdding] = useState(false)
  const rows = useMemo(() => ranking({ waters, evals } as never), [waters, evals])
  const open = (id: string) => props.f7router?.navigate(`/agua/${id}/`)

  const points = rows
    .filter(([, e]) => e.profile.gh != null && e.profile.kh != null)
    .map(([w, e]) => ({ id: w.id, gh: e.profile.gh!, kh: e.profile.kh!, verdict: e.verdict }))
  const n = rows.length
  const flip = useFlip(rows.map(([w]) => w.id).join())
  const primeiraCarga = entradaHome.size === 0

  return (
    <Page
      className="home"
      onPageAfterIn={() => changed && setTimeout(clearChanged, 2600)}
      onPageInit={() => changed && setTimeout(clearChanged, 2600)}
    >
      <Navbar large className="espresso" title="Brewater">
        <NavRight>
          <Link iconF7="plus" aria-label="Nova água" onClick={() => setAdding(true)} />
        </NavRight>
      </Navbar>

      <div className="hero">
        <Chart
          points={points}
          onSelect={open}
          label={n ? `Gráfico de dureza e alcalinidade com ${points.length} águas` : 'Gráfico vazio com a zona ideal da SCA'}
        />
        <p className={`hero-caption ${rise(1).className}`} style={rise(1).style}>
          {n === 0
            ? 'Cada água vira um ponto aqui. Quanto mais perto da faixa azul, melhor para o café.'
            : `${n} ${n === 1 ? 'água' : 'águas'} no gráfico da SCA. Toque num ponto para abrir.`}
        </p>
      </div>

      {loaded && n === 0 && (
        <Block className="first">
          <h2 {...rise(2)}>Qual água vai no seu café?</h2>
          <p {...rise(3)}>Fotografe a tabela de composição do rótulo. Eu leio os minerais, dou uma nota e digo como melhorar.</p>
          <Button {...rise(4)} large fill round onClick={() => pickPhoto('camera')}>
            <Icon aria-hidden="true" f7="camera_fill" />Fotografar rótulo
          </Button>
          <Button {...rise(5)} large tonal round onClick={() => pickPhoto('library')}>
            <Icon aria-hidden="true" f7="photo" />Escolher foto
          </Button>
          <Button {...rise(6)} onClick={() => openEditor({ original: null })}>Digitar os valores</Button>
        </Block>
      )}

      {n > 0 && (
        <div ref={flip}>
        <List strong inset dividers className="waters">
          {rows.map(([w, e], i) => {
            const a = atrasoDaLinha(w.id, i, primeiraCarga)
            return (
            <ListItem
              key={w.id}
              link={`/agua/${w.id}/`}
              title={w.brand}
              className={`rise${w.id === changed ? ' changed' : ''}`}
              style={{ animationDelay: `${a}ms` }}
              data-id={w.id}
            >
              <ScoreTile slot="media" score={e.score} verdict={e.verdict} />
              <div slot="footer">{resumo(w, e, waters)}</div>
              {e.profile.gh != null && e.profile.kh != null && (
                <div slot="after" className="gh-kh num">
                  <span>GH {fmt(e.profile.gh, 0)}</span>
                  <span>KH {fmt(e.profile.kh, 0)}</span>
                </div>
              )}
            </ListItem>
            )
          })}
        </List>
        </div>
      )}

      <Actions animate={ANIMATE} opened={adding} onActionsClosed={() => setAdding(false)}>
        <ActionsGroup>
          <ActionsLabel>Fotografe a tabela de composição do rótulo</ActionsLabel>
          <ActionsButton onClick={() => pickPhoto('camera')}>Fotografar rótulo</ActionsButton>
          <ActionsButton onClick={() => pickPhoto('library')}>Escolher foto</ActionsButton>
          <ActionsButton onClick={() => openEditor({ original: null, paste: true })}>Colar texto do rótulo</ActionsButton>
          <ActionsButton onClick={() => openEditor({ original: null })}>Digitar valores</ActionsButton>
        </ActionsGroup>
        <ActionsGroup>
          <ActionsButton strong>Cancelar</ActionsButton>
        </ActionsGroup>
      </Actions>
    </Page>
  )
}

/** Veredito e, quando ela não é boa, o caminho mais curto para melhorar */
function resumo(w: WaterLabel, e: Evaluation, todas: WaterLabel[]) {
  const titulo = VERDICTS[e.verdict].title
  if (e.verdict === 'EXCELENTE' || e.verdict === 'INSUFICIENTE') return titulo
  const m = [melhorMistura(w, e.profile, todas), melhorDiluicao(e.profile)].filter(Boolean).sort((a, b) => b!.nota - a!.nota)[0]
  if (m) {
    const pct = percentual(m)
    return m.parceira
      ? `${titulo} · com ${m.parceira.brand} vai a ${m.nota}`
      : `${titulo} · com ${100 - pct}% de destilada vai a ${m.nota}`
  }
  return precisaMineralizar(e.profile) ? `${titulo} · falta mineral` : titulo
}

/**
 * Quando a ordem muda (uma água editada subiu ou desceu), cada linha desliza da posição antiga
 * para a nova em vez de pular.
 */
function useFlip(order: string) {
  const ref = useRef<HTMLDivElement>(null)
  const pos = useRef(new Map<string, number>())
  useLayoutEffect(() => {
    const el = ref.current
    if (!el) return
    const items = [...el.querySelectorAll<HTMLElement>('li[data-id]')]
    const reduce = matchMedia('(prefers-reduced-motion: reduce)').matches
    for (const li of items) {
      const id = li.dataset.id!
      const top = li.getBoundingClientRect().top
      const antes = pos.current.get(id)
      if (antes != null && antes !== top && !reduce) {
        li.animate([{ transform: `translateY(${antes - top}px)` }, { transform: 'none' }], {
          duration: 520,
          easing: 'cubic-bezier(0.16, 1, 0.3, 1)',
        })
      }
      pos.current.set(id, top)
    }
  }, [order])
  return ref
}
