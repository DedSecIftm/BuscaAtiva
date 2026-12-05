import type { Periodo } from './api.ts'

// Datas no formato AAAA-MM-DD, o mesmo do <input type="date"> e do backend. Comparar esses textos funciona como
// comparar as datas, porque a ordem dos caracteres é a mesma da cronológica.

// Data local do navegador. toISOString() não serve: ele usa UTC e, à noite no Brasil, já devolveria o dia seguinte.
export function paraIso(data: Date): string {
  const dois = (n: number) => String(n).padStart(2, '0')
  return `${data.getFullYear()}-${dois(data.getMonth() + 1)}-${dois(data.getDate())}`
}

// Do primeiro dia do mês atual até hoje.
export function periodoPadrao(hoje = new Date()): Periodo {
  return { inicio: paraIso(new Date(hoje.getFullYear(), hoje.getMonth(), 1)), fim: paraIso(hoje) }
}

// Mesmas regras do backend. Devolve o problema de cada campo, ou nada se o período estiver certo.
export function problemasDoPeriodo({ inicio, fim }: Periodo, hoje = paraIso(new Date())): Partial<Periodo> {
  const problemas: Partial<Periodo> = {}
  if (!inicio) problemas.inicio = 'Informe a data de início.'
  if (!fim) problemas.fim = 'Informe a data de fim.'
  else if (fim > hoje) problemas.fim = 'O período não pode terminar no futuro.'
  if (inicio && fim && inicio > fim) problemas.inicio = 'O início deve ser anterior ou igual ao fim.'
  return problemas
}

// "2026-11-05" → "05/11/2026", sem passar por Date (que poderia trocar o dia por causa do fuso).
export function formatarData(iso: string): string {
  const [ano, mes, dia] = iso.split('-')
  return `${dia}/${mes}/${ano}`
}

export function formatarPeriodo({ inicio, fim }: Periodo): string {
  return `${formatarData(inicio)} a ${formatarData(fim)}`
}
