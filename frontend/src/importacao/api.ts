import { fetchAutenticado } from '../autenticacao/fetchAutenticado.ts'

// Linha da planilha que ficou fora da importação. INVALIDA: dados com erro; DUPLICADA: o aluno aparece de novo mais
// abaixo e vale a última ocorrência.
export interface ErroDeLinha {
  linha: number
  tipo: 'INVALIDA' | 'DUPLICADA'
  mensagem: string
}

export interface AlunoDoRelatorio {
  idDoAluno: string
  nome: string
  idTurma: string
}

// Totais de uma importação, como aparecem no histórico (GET /api/importacoes).
export interface ResumoDaImportacao {
  id: string
  dataHora: string // instante em ISO 8601, por exemplo "2026-12-01T17:02:00Z"
  nomeArquivo: string
  usuario: string | null
  periodoInicio: string // AAAA-MM-DD
  periodoFim: string
  totalDeLinhas: number
  linhasValidas: number
  linhasComErro: number
  linhasDuplicadas: number
  alunosCriados: number
  alunosAtualizados: number
}

// Relatório completo (resposta de POST /api/importacoes e de GET /api/importacoes/{id}).
// totalDeLinhas = linhasValidas + linhasComErro + linhasDuplicadas.
export interface ResultadoDaImportacao extends ResumoDaImportacao {
  turmasCriadas: number
  alunosSemResponsavel: number
  erros: ErroDeLinha[]
  alunosNovos: AlunoDoRelatorio[]
  semResponsavel: AlunoDoRelatorio[]
}

export interface Periodo {
  inicio: string // AAAA-MM-DD, o formato do <input type="date"> e o que o backend espera
  fim: string
}

// Lançado quando o envio é cancelado pelo usuário (via AbortSignal).
export class ImportacaoCancelada extends Error {
  constructor() {
    super('Importação cancelada.')
  }
}

const SEM_CONEXAO = 'Não foi possível conectar ao servidor. Verifique sua conexão e tente novamente.'

async function mensagemDeErro(resposta: Response): Promise<string> {
  const corpo = await resposta.json().catch(() => ({}))
  if (resposta.status === 413) return 'O arquivo é grande demais. O limite é de 10 MB.'
  return corpo.detail ?? 'Ocorreu um erro no servidor. Tente novamente.'
}

// O backend lê a planilha .xlsx inteira: o arquivo vai como está, no campo "arquivo", junto com o período.
export async function importarPlanilha(
  arquivo: File,
  periodo: Periodo,
  sinal?: AbortSignal,
): Promise<ResultadoDaImportacao> {
  const corpoDoEnvio = new FormData()
  corpoDoEnvio.append('arquivo', arquivo)
  corpoDoEnvio.append('inicio', periodo.inicio)
  corpoDoEnvio.append('fim', periodo.fim)

  let resposta: Response
  try {
    // Sem Content-Type: o navegador define o multipart com o separador correto.
    resposta = await fetchAutenticado('/api/importacoes', { method: 'POST', body: corpoDoEnvio, signal: sinal })
  } catch {
    if (sinal?.aborted) throw new ImportacaoCancelada()
    throw new Error(SEM_CONEXAO)
  }

  if (!resposta.ok) throw new Error(await mensagemDeErro(resposta))
  return resposta.json()
}

async function buscarJson<T>(caminho: string): Promise<T> {
  let resposta: Response
  try {
    resposta = await fetchAutenticado(caminho)
  } catch {
    throw new Error(SEM_CONEXAO)
  }
  if (!resposta.ok) throw new Error(await mensagemDeErro(resposta))
  return resposta.json()
}

export function listarImportacoes(): Promise<ResumoDaImportacao[]> {
  return buscarJson('/api/importacoes')
}

export function buscarImportacao(id: string): Promise<ResultadoDaImportacao> {
  return buscarJson(`/api/importacoes/${encodeURIComponent(id)}`)
}
