import { fetchAutenticado } from '../autenticacao/fetchAutenticado.ts'
import { ErroApi } from '../regras/api.ts'
import type { DadosModelo, ErrosDoModelo, ModeloDeMensagem, Variavel } from './tipos.ts'

// Na API, o erro das variáveis desconhecidas vem num campo próprio; na tela ele pertence ao conteúdo.
const CAMPOS_DO_SERVIDOR: Record<string, keyof DadosModelo> = { variaveisValidas: 'conteudo' }

async function requisitar<T>(caminho: string, opcoes: RequestInit = {}): Promise<T> {
  let resposta: Response
  try {
    resposta = await fetchAutenticado('/api/modelos-mensagem' + caminho, {
      ...opcoes,
      headers: { 'Content-Type': 'application/json' },
    })
  } catch {
    throw new ErroApi<DadosModelo>('Não foi possível conectar ao servidor. Verifique sua conexão e tente novamente.')
  }
  if (!resposta.ok) {
    const corpo = await resposta.json().catch(() => ({}))
    const erros: ErrosDoModelo = {}
    Object.entries((corpo.erros ?? {}) as Record<string, string>).forEach(([campo, mensagem]) => {
      erros[CAMPOS_DO_SERVIDOR[campo] ?? (campo as keyof DadosModelo)] = mensagem
    })
    throw new ErroApi<DadosModelo>(corpo.detail ?? 'Ocorreu um erro no servidor. Tente novamente.', erros, resposta.status)
  }
  return resposta.json()
}

const corpo = (d: DadosModelo) =>
  JSON.stringify({ titulo: d.titulo.trim(), conteudo: d.conteudo.trim(), idRegra: d.idRegra })

export const listarModelos = () => requisitar<ModeloDeMensagem[]>('')
export const listarVariaveis = () => requisitar<Variavel[]>('/variaveis')
export const criarModelo = (d: DadosModelo) => requisitar<ModeloDeMensagem>('', { method: 'POST', body: corpo(d) })
export const atualizarModelo = (id: string, d: DadosModelo) =>
  requisitar<ModeloDeMensagem>(`/${id}`, { method: 'PUT', body: corpo(d) })
export const definirModeloAtivo = (id: string, ativo: boolean) =>
  requisitar<ModeloDeMensagem>(`/${id}/ativo`, { method: 'PATCH', body: JSON.stringify({ ativo }) })
