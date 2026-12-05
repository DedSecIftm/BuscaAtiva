export type StatusDaPendencia = 'AGUARDANDO_RESPONSAVEL' | 'NA_FILA_DE_ENVIO' | 'FALHOU' | 'ENVIADA'

export interface Pendencia {
  id: string
  idDoAluno: string
  nomeDoAluno: string
  idTurma: string
  faltas: number
  percentualPresenca: number
  status: StatusDaPendencia
  erro: string | null
  etapasConcluidas: string[]
  criadoEm: string
  atualizadoEm: string
}

export type ResumoDasFilas = Record<StatusDaPendencia, number>

export const FILAS: { status: StatusDaPendencia; rotulo: string; descricao: string }[] = [
  {
    status: 'AGUARDANDO_RESPONSAVEL',
    rotulo: 'Sem responsável',
    descricao: 'Alunos sem responsável cadastrado. Cadastre um responsável e o aluno segue para a fila de envio.',
  },
  {
    status: 'NA_FILA_DE_ENVIO',
    rotulo: 'Na fila de envio',
    descricao: 'Alunos prontos, esperando o processamento automático.',
  },
  {
    status: 'FALHOU',
    rotulo: 'Com falha',
    descricao: 'O processamento falhou. Confira o motivo e tente de novo; as etapas que já deram certo não se repetem.',
  },
  { status: 'ENVIADA', rotulo: 'Processados', descricao: 'Alunos que já passaram por todas as etapas.' },
]
