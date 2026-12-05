import { fetchAutenticado } from '../autenticacao/fetchAutenticado.ts'
import { ErroApi } from '../regras/api.ts'
import type { Aluno, DadosAluno, DadosTurma, DadosResponsavel, Responsavel, Turma } from './tipos.ts'

async function requisitar<T>(caminho: string, opcoes: RequestInit = {}): Promise<T> {
  let resposta: Response
  try {
    resposta = await fetchAutenticado('/api' + caminho, {
      ...opcoes,
      headers: { 'Content-Type': 'application/json' },
    })
  } catch {
    throw new ErroApi<Record<string, unknown>>('Não foi possível conectar ao servidor. Verifique sua conexão e tente novamente.')
  }
  if (!resposta.ok) {
    const corpo = await resposta.json().catch(() => ({}))
    throw new ErroApi<Record<string, unknown>>(corpo.detail ?? 'Ocorreu um erro no servidor. Tente novamente.', corpo.erros, resposta.status)
  }
  return resposta.status === 204 ? (undefined as T) : resposta.json()
}

const corpo = (d: DadosResponsavel) => JSON.stringify({ ...d, email: d.email.trim() || null })

export const listarAlunos = () => requisitar<Aluno[]>('/alunos')
export const buscarAluno = (idAluno: string) => requisitar<Aluno>(`/alunos/${encodeURIComponent(idAluno)}`)
export const criarAluno = (d: DadosAluno) =>
  requisitar<Aluno>('/alunos', {
    method: 'POST',
    body: JSON.stringify({ idDoAluno: d.idDoAluno.trim(), nome: d.nome.trim(), idTurma: d.idTurma }),
  })
export const atualizarAluno = (idAluno: string, d: DadosAluno) =>
  requisitar<Aluno>(`/alunos/${encodeURIComponent(idAluno)}`, {
    method: 'PUT',
    body: JSON.stringify({ nome: d.nome.trim(), idTurma: d.idTurma }),
  })
export const inativarAluno = (idAluno: string) =>
  requisitar<Aluno>(`/alunos/${encodeURIComponent(idAluno)}/inativar`, { method: 'POST' })
export const reativarAluno = (idAluno: string) =>
  requisitar<Aluno>(`/alunos/${encodeURIComponent(idAluno)}/reativar`, { method: 'POST' })
export const listarTurmas = () => requisitar<Turma[]>('/turmas')
export const listarResponsaveis = (idAluno: string) => requisitar<Responsavel[]>(`/alunos/${idAluno}/responsaveis`)
export const criarResponsavel = (idAluno: string, d: DadosResponsavel) =>
  requisitar<Responsavel>(`/alunos/${idAluno}/responsaveis`, { method: 'POST', body: corpo(d) })
export const atualizarResponsavel = (id: string, d: DadosResponsavel) =>
  requisitar<Responsavel>(`/responsaveis/${id}`, { method: 'PUT', body: corpo(d) })
export const excluirResponsavel = (id: string) => requisitar<void>(`/responsaveis/${id}`, { method: 'DELETE' })
export const criarTurma = (d: DadosTurma) =>
  requisitar<Turma>('/turmas', {
    method: 'POST',
    body: JSON.stringify({
      idTurma: d.idTurma.trim(),
      ano: Number(d.ano),
      nivelEscolar: d.nivelEscolar,
      tipoEnsino: d.tipoEnsino.trim() || null,
      periodo: d.periodo || null,
    }),
  })
