import { type CSSProperties, useEffect, useRef, useState } from 'react'

/*
 * Vocabulário de movimento do iPhone. Espelha app/.../ui/Motion.kt: mesmas durações, mesmo passo
 * de escalonamento e a mesma curva ease-out-quart. As versões em CSS ficam em styles.css
 * (--ease-out-quart, --ease-spring, --stagger); o que precisa de JS passa por aqui.
 * Tabela completa no DESIGN.md, seção Motion.
 */

/** Contagem da nota (Android: CONTAGEM_NOTA_MS) */
export const CONTAGEM_MS = 900
/** Passo entre itens do escalonamento e teto do atraso total (Android: PASSO/TETO_ESCALONADO_MS) */
export const PASSO_MS = 65
export const TETO_MS = 900

export const reduzido = () => typeof matchMedia === 'function' && matchMedia('(prefers-reduced-motion: reduce)').matches

/** Para a prop `animate` do Framework7 (páginas, popups, action sheets): sem animação com movimento reduzido */
export const ANIMATE = !reduzido()

/** ease-out-quart: cubic-bezier(0.25, 1, 0.5, 1) do DESIGN.md, aqui como função para o rAF */
export const easeOutQuart = (t: number) => 1 - (1 - t) ** 4

/** Atraso do item de ordem [i] no escalonamento, com teto. */
export const atraso = (i: number, base = 0, passo = PASSO_MS) => base + Math.min(i * passo, TETO_MS)

/** Entrada escalonada em CSS (classe .rise): o item sobe e aparece depois de [atraso]. */
export function rise(i: number, base = 0, passo = PASSO_MS): { className: string; style: CSSProperties } {
  return { className: 'rise', style: { animationDelay: `${atraso(i, base, passo)}ms` } }
}

/**
 * Conta de 0 (ou do valor anterior) até [alvo] com ease-out-quart. Com movimento reduzido devolve
 * o número final direto. null fica null (sem nota).
 */
export function useCountUp(alvo: number | null, { atrasoMs = 250, duracao = CONTAGEM_MS } = {}) {
  const [v, setV] = useState<number | null>(() => (alvo == null || reduzido() ? alvo : 0))
  const atual = useRef(v ?? 0)
  const primeira = useRef(true)
  useEffect(() => {
    if (alvo == null) return setV(null)
    if (reduzido()) {
      atual.current = alvo
      return setV(alvo)
    }
    const de = atual.current
    const espera = primeira.current ? atrasoMs : 0
    primeira.current = false
    const inicio = performance.now() + espera
    let raf = 0
    const tick = (agora: number) => {
      const k = Math.min(Math.max((agora - inicio) / duracao, 0), 1)
      const n = Math.round(de + (alvo - de) * easeOutQuart(k))
      atual.current = n
      setV(n)
      if (k < 1) raf = requestAnimationFrame(tick)
    }
    raf = requestAnimationFrame(tick)
    return () => cancelAnimationFrame(raf)
  }, [alvo])
  return v
}

/** Número que conta até o valor. Leitores de tela recebem só o valor final. */
export function CountUp({ value, atrasoMs, duracao }: { value: number | null; atrasoMs?: number; duracao?: number }) {
  const v = useCountUp(value, { atrasoMs, duracao })
  return (
    <>
      <span aria-hidden="true">{v ?? '–'}</span>
      <span className="sr-only">{value ?? 'sem nota'}</span>
    </>
  )
}
