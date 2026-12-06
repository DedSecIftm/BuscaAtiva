import { fetchAutenticado } from '../autenticacao/fetchAutenticado.ts'
import { TAMANHO_DA_PAGINA } from '../comum/paginacao.ts'
import type { Pagina } from '../comum/paginacao.ts'
import type { FiltroDeMensagens, Mensagem, ResumoDasMensagens } from './tipos.ts'

async function requisitar<T>(caminho: string, opcoes: RequestInit = {}): Promise<T> {
  let resposta: Response
  try {
    resposta = await fetchAutenticado('/api/mensagens' + caminho, {
      ...opcoes,
      headers: { 'Content-Type': 'application/json' },
    })
  } catch {
    throw new Error('Não foi possível conectar ao servidor. Verifique sua conexão e tente novamente.')
  }
  if (!resposta.ok) {
    const corpo = await resposta.json().catch(() => ({}))
    throw new Error(corpo.detail ?? 'Ocorreu um erro no servidor. Tente novamente.')
  }
  return resposta.json()
}

/** Uma página de mensagens, da mais recente para a mais antiga; os filtros são aplicados no servidor. */
export function listarMensagens(f: FiltroDeMensagens) {
  const parametros = new URLSearchParams({ pagina: String(f.pagina), tamanho: String(TAMANHO_DA_PAGINA) })
  if (f.busca.trim()) parametros.set('busca', f.busca.trim())
  if (f.status) parametros.set('status', f.status)
  if (f.de) parametros.set('de', f.de)
  if (f.ate) parametros.set('ate', f.ate)
  return requisitar<Pagina<Mensagem>>(`?${parametros}`)
}

export const resumoDasMensagens = () => requisitar<ResumoDasMensagens>('/resumo')

// Tenta enviar agora uma mensagem pendente; devolve a mensagem como ficou.
export const enviarMensagem = (id: string) => requisitar<Mensagem>(`/${id}/enviar`, { method: 'POST' })

export const cancelarMensagem = (id: string) =>
  requisitar<Mensagem>(`/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status: 'CANCELADA' }) })
