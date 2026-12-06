import { fetchAutenticado } from '../autenticacao/fetchAutenticado.ts'

export type SituacaoDaConexao = 'CONECTADO' | 'DESCONECTADO' | 'INDISPONIVEL'

export interface StatusDaComunicacao {
  provedor: string
  situacao: SituacaoDaConexao
  detalhe: string | null
}

export async function consultarStatusDaComunicacao(): Promise<StatusDaComunicacao> {
  const resposta = await fetchAutenticado('/api/comunicacao/status')
  if (!resposta.ok) throw new Error('Não foi possível consultar a conexão do WhatsApp.')
  return resposta.json()
}
