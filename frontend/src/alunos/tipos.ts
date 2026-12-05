export interface Turma {
  idTurma: string
  ano: number
  nivelEscolar: string
  tipoEnsino: string
  periodo: string
}

export interface Aluno {
  idDoAluno: string
  nome: string
  turma: Turma
  quantidadeResponsaveis: number
  ativo: boolean
}

export interface Responsavel {
  id: string
  idDoAluno: string
  nome: string
  grauParentesco: string
  telefone: string
  email: string | null
}

export interface DadosResponsavel {
  nome: string
  grauParentesco: string
  telefone: string
  email: string
}

export function validarResponsavel(r: DadosResponsavel): Partial<Record<keyof DadosResponsavel, string>> {
  const erros: Partial<Record<keyof DadosResponsavel, string>> = {}
  if (!r.nome.trim()) erros.nome = 'Informe o nome.'
  if (!r.grauParentesco.trim()) erros.grauParentesco = 'Informe o grau de parentesco.'
  if (r.telefone.replace(/\D/g, '').length < 10) erros.telefone = 'Informe um telefone válido, com DDD.'
  if (r.email.trim() && !/^\S+@\S+\.\S+$/.test(r.email.trim())) erros.email = 'Informe um e-mail válido.'
  return erros
}

export interface DadosAluno {
  idDoAluno: string
  nome: string
  idTurma: string
}

export const TAMANHO_MAX_MATRICULA = 16
export const TAMANHO_MAX_NOME = 100

export function validarAluno(a: DadosAluno): Partial<Record<keyof DadosAluno, string>> {
  const erros: Partial<Record<keyof DadosAluno, string>> = {}
  if (!a.idDoAluno.trim()) erros.idDoAluno = 'Informe a matrícula.'
  else if (a.idDoAluno.trim().length > TAMANHO_MAX_MATRICULA)
    erros.idDoAluno = `A matrícula pode ter no máximo ${TAMANHO_MAX_MATRICULA} caracteres.`
  if (!a.nome.trim()) erros.nome = 'Informe o nome.'
  else if (a.nome.trim().length > TAMANHO_MAX_NOME) erros.nome = `O nome pode ter no máximo ${TAMANHO_MAX_NOME} caracteres.`
  if (!a.idTurma) erros.idTurma = 'Selecione a turma.'
  return erros
}
