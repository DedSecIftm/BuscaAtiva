export type StatusDaMensagem = 'PENDENTE' | 'ENVIADA' | 'ENTREGUE' | 'FALHA' | 'CANCELADA'

export interface Destinatario {
  nome: string
  grauParentesco: string
  telefone: string
}

export interface Mensagem {
  id: string
  idDoAluno: string
  nomeDoAluno: string
  idTurma: string
  destinatario: Destinatario | null
  idRegra: string
  nomeDaRegra: string
  conteudo: string
  status: StatusDaMensagem
  criadoEm: string
  enviadoEm: string | null
  // Motivo do último problema de envio, se houve, e quantas vezes o envio foi tentado.
  erroDeEnvio: string | null
  tentativasDeEnvio: number
}

export const SITUACOES: Record<StatusDaMensagem, { rotulo: string; cor: 'default' | 'info' | 'success' | 'error' | 'warning' }> = {
  PENDENTE: { rotulo: 'Pendente', cor: 'warning' },
  ENVIADA: { rotulo: 'Enviada', cor: 'info' },
  ENTREGUE: { rotulo: 'Entregue', cor: 'success' },
  FALHA: { rotulo: 'Falha', cor: 'error' },
  CANCELADA: { rotulo: 'Cancelada', cor: 'default' },
}

export type ResumoDasMensagens = Record<StatusDaMensagem, number>

export interface FiltroDeMensagens {
  busca: string
  status: StatusDaMensagem | ''
  de: string
  ate: string
  pagina: number
}
