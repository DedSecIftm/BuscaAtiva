export interface RegraDoAluno {
  id: string
  nome: string
}

// Aluno que se enquadra em ao menos uma regra de irregularidade ativa.
export interface Irregular {
  idDoAluno: string
  nome: string
  idTurma: string
  faltas: number
  percentualPresenca: number
  regras: RegraDoAluno[]
  quantidadeResponsaveis: number
}

export interface ImportacaoConsultada {
  id: string
  dataHora: string
  nomeArquivo: string
  periodoInicio: string // AAAA-MM-DD
  periodoFim: string
}

export interface Irregulares {
  importacao: ImportacaoConsultada | null
  alunos: Irregular[]
}

export interface ModeloDeMensagem {
  id: string
  titulo: string
  conteudo: string
  idRegra: string
  nomeDaRegra: string
  ativo: boolean
}

// Sem conteudo, o aluno não entra no envio; o motivo explica por quê.
export interface Previa {
  idDoAluno: string
  nome: string
  conteudo: string | null
  semResponsavel: boolean
  motivo: string | null
}

export interface ItemDeEnvio {
  idDoAluno: string
  conteudo: string
}

export interface ConfirmacaoDeEnvio {
  criadas: number
  idsDasMensagens: string[]
  ignorados: { idDoAluno: string; motivo: string }[]
}

export type StatusDaMensagem = 'PENDENTE' | 'ENVIADA' | 'ENTREGUE' | 'FALHA' | 'CANCELADA'

// Mensagem que falhou, ou que continua pendente com um erro (por exemplo, WhatsApp desconectado).
export interface MensagemComProblema {
  id: string
  idDoAluno: string
  nomeDoAluno: string
  status: StatusDaMensagem
  erro: string | null
  tentativas: number
}

export interface AndamentoDoEnvio {
  total: number
  pendentes: number
  enviadas: number
  entregues: number
  falhas: number
  canceladas: number
  concluido: boolean
  comProblema: MensagemComProblema[]
  idsPendentes: string[]
}

export const LIMITE_DA_MENSAGEM = 1000

export const semResponsavel = (aluno: Irregular) => aluno.quantidadeResponsaveis === 0

// O modelo é ligado a uma regra: só faz sentido enviá-lo a quem se enquadra nela. Sem regras ativas, a lista de regras do
// aluno vem vazia e qualquer modelo serve.
export const seEnquadraNoModelo = (aluno: Irregular, modelo: ModeloDeMensagem | undefined) =>
  !modelo || aluno.regras.length === 0 || aluno.regras.some((r) => r.id === modelo.idRegra)

export const dataBr = (iso: string) => iso.split('-').reverse().join('/')

export const numeroBr = (valor: number) => valor.toLocaleString('pt-BR', { maximumFractionDigits: 2 })
