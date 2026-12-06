import { fetchAutenticado } from '../autenticacao/fetchAutenticado.ts'
import { TAMANHO_DA_PAGINA } from '../comum/paginacao.ts'
import type { Pagina } from '../comum/paginacao.ts'
import type { Pendencia, ResumoDasFilas, StatusDaPendencia } from './tipos.ts'

async function requisitar<T>(caminho: string, opcoes: RequestInit = {}): Promise<T> {
  let resposta: Response
  try {
    resposta = await fetchAutenticado('/api/pendencias' + caminho, opcoes)
  } catch {
    throw new Error('Não foi possível conectar ao servidor. Verifique sua conexão e tente novamente.')
  }
  if (!resposta.ok) {
    const corpo = await resposta.json().catch(() => ({}))
    throw new Error(corpo.detail ?? 'Ocorreu um erro no servidor. Tente novamente.')
  }
  return resposta.status === 204 ? (undefined as T) : resposta.json()
}

export const listarPendencias = (status: StatusDaPendencia, pagina: number) =>
  requisitar<Pagina<Pendencia>>(`?status=${status}&pagina=${pagina}&tamanho=${TAMANHO_DA_PAGINA}`)
export const resumoDasFilas = () => requisitar<ResumoDasFilas>('/resumo')
export const reenfileirar = (id: string) => requisitar<Pendencia>(`/${id}/reenfileirar`, { method: 'POST' })
export const removerDaFila = (id: string) => requisitar<void>(`/${id}`, { method: 'DELETE' })
