import { fetchAutenticado } from '../autenticacao/fetchAutenticado.ts'
import type { AndamentoDoEnvio, ConfirmacaoDeEnvio, ItemDeEnvio, Irregulares, ModeloDeMensagem, Previa } from './tipos.ts'

async function requisitar<T>(caminho: string, opcoes: RequestInit = {}): Promise<T> {
  let resposta: Response
  try {
    resposta = await fetchAutenticado('/api' + caminho, {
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

export const listarIrregulares = (idImportacao?: string) =>
  requisitar<Irregulares>('/envio/irregulares' + (idImportacao ? `?idImportacao=${encodeURIComponent(idImportacao)}` : ''))

export const listarModelosAtivos = () => requisitar<ModeloDeMensagem[]>('/modelos-mensagem?ativo=true')

export const gerarPrevias = (idModelo: string, idsDosAlunos: string[]) =>
  requisitar<Previa[]>('/envio/previas', { method: 'POST', body: JSON.stringify({ idModelo, idsDosAlunos }) })

export const confirmarEnvio = (idModelo: string, itens: ItemDeEnvio[]) =>
  requisitar<ConfirmacaoDeEnvio>('/envio/confirmar', { method: 'POST', body: JSON.stringify({ idModelo, itens }) })

export const consultarAndamento = (ids: string[]) =>
  requisitar<AndamentoDoEnvio>('/envio/andamento', { method: 'POST', body: JSON.stringify({ ids }) })

// Tenta de novo uma mensagem que ficou pendente ou falhou (o servidor só aceita as pendentes).
export const reenviarMensagem = (id: string) => requisitar<unknown>(`/mensagens/${encodeURIComponent(id)}/enviar`, { method: 'POST' })
