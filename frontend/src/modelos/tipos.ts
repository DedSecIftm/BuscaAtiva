export const TITULO_MAX = 100
export const CONTEUDO_MAX = 1000

export interface ModeloDeMensagem {
  id: string
  titulo: string
  conteudo: string
  idRegra: string
  nomeDaRegra: string
  ativo: boolean
  criadoEm: string
}

// Dados editados no formulário.
export interface DadosModelo {
  titulo: string
  conteudo: string
  idRegra: string
}

export interface Variavel {
  nome: string
  uso: string
  descricao: string
}

// Mesmo formato aceito pelo servidor: {{nome}}, com espaços opcionais dentro das chaves.
const VARIAVEL = /\{\{\s*([^{}\s]*)\s*\}\}/g

export function variaveisUsadas(conteudo: string): string[] {
  return Array.from(conteudo.matchAll(VARIAVEL), (m) => m[1])
}

export function variaveisDesconhecidas(conteudo: string, conhecidas: Variavel[]): string[] {
  const nomes = new Set(conhecidas.map((v) => v.nome))
  return [...new Set(variaveisUsadas(conteudo).filter((n) => !nomes.has(n)))]
}

export type ErrosDoModelo = Partial<Record<keyof DadosModelo, string>>

export function validarModelo(dados: DadosModelo, conhecidas: Variavel[]): ErrosDoModelo {
  const erros: ErrosDoModelo = {}
  if (!dados.titulo.trim()) erros.titulo = 'Dê um título para o modelo.'
  else if (dados.titulo.trim().length > TITULO_MAX) erros.titulo = `O título pode ter no máximo ${TITULO_MAX} caracteres.`
  if (!dados.conteudo.trim()) erros.conteudo = 'Escreva o conteúdo do modelo.'
  else if (dados.conteudo.trim().length > CONTEUDO_MAX) erros.conteudo = `O conteúdo pode ter no máximo ${CONTEUDO_MAX} caracteres.`
  else {
    const desconhecidas = variaveisDesconhecidas(dados.conteudo, conhecidas)
    if (desconhecidas.length > 0) {
      erros.conteudo = `Variável desconhecida: ${desconhecidas.map((n) => `{{${n}}}`).join(', ')}. Use as variáveis da lista.`
    }
  }
  if (!dados.idRegra) erros.idRegra = 'Escolha a regra de irregularidade do modelo.'
  return erros
}

// Valores de exemplo para a pré-visualização do texto no formulário.
const EXEMPLOS: Record<string, string> = {
  nomeAluno: 'Maria da Silva',
  primeiroNomeAluno: 'Maria',
  turma: '2079040',
  nomeResponsavel: 'Ana da Silva',
  grauParentesco: 'Mãe',
  faltas: '12',
  percentualPresenca: '78,5',
  periodoInicio: '02/03/2026',
  periodoFim: '30/06/2026',
}

export function preencherComExemplo(conteudo: string, regra?: { nome: string; quantidadeFaltas: number }): string {
  return conteudo.replace(VARIAVEL, (original, nome: string) => {
    if (nome === 'nomeRegra') return regra?.nome ?? original
    if (nome === 'faltasDaRegra') return regra ? String(regra.quantidadeFaltas) : original
    return EXEMPLOS[nome] ?? original
  })
}
