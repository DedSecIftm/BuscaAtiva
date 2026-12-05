// O backend só importa planilhas .xlsx. A leitura aqui serve para validar o arquivo e mostrar a prévia antes de enviar;
// as regras espelham as do LeitorDePlanilha do backend, que continua sendo quem decide.
export type TipoArquivo = 'Excel'

export type Linha = Record<string, string>

export interface Tabela {
  colunas: string[]
  linhas: Linha[]
  // Número de cada linha na planilha (o mesmo que o backend usa nas mensagens de erro).
  numeros: number[]
  // Problema de cada linha, pelo índice em `linhas`. Linhas com problema são ignoradas pelo backend.
  problemas: Record<number, string>
  // Falso quando nenhuma linha tem todas as colunas esperadas: o backend recusa o arquivo inteiro.
  cabecalhoEncontrado: boolean
  turmas: number
}

export const LIMITE_DE_TAMANHO = 10 * 1024 * 1024 // o mesmo do spring.servlet.multipart.max-file-size

const EXTENSOES: Record<string, TipoArquivo> = {
  xlsx: 'Excel',
}

export function tipoDoArquivo(arquivo: File): TipoArquivo | undefined {
  const extensao = arquivo.name.split('.').pop()?.toLowerCase() ?? ''
  return EXTENSOES[extensao]
}

// Motivo para recusar o arquivo antes mesmo de lê-lo, ou undefined se ele pode ser lido.
export function motivoDaRecusa(arquivo: File): string | undefined {
  if (!tipoDoArquivo(arquivo)) return 'formato não aceito, use uma planilha Excel (.xlsx)'
  if (arquivo.size === 0) return 'o arquivo está vazio'
  if (arquivo.size > LIMITE_DE_TAMANHO) return 'o arquivo passa do limite de 10 MB'
  return undefined
}

export function formatarTamanho(bytes: number): string {
  if (bytes < 1024) return `${bytes} bytes`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

export function dataDeModificacao(arquivo: File): string {
  return new Date(arquivo.lastModified).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' })
}

function paraTexto(valor: unknown): string {
  if (valor === null || valor === undefined) return ''
  if (valor instanceof Date) return valor.toLocaleDateString('pt-BR')
  if (typeof valor === 'object') return JSON.stringify(valor)
  return String(valor)
}

export const COLUNAS_ESPERADAS = ['Turma', 'ID SIMADE', 'Estudante', '% de presença', 'Faltas']
const CHAVES_ESPERADAS = COLUNAS_ESPERADAS.map(normalizar)

function normalizar(texto: string): string {
  return texto
    .normalize('NFD')
    .replace(/\p{M}/gu, '')
    .replace(/\s+/g, '')
    .toLowerCase()
}

// Como no backend, o cabeçalho pode vir depois de linhas de título: procura nas primeiras linhas a que tem todas as
// colunas esperadas. Devolve -1 se nenhuma linha tiver.
function posicaoDoCabecalho(linhas: unknown[][]): number {
  return linhas.slice(0, 21).findIndex((linha) => {
    const nomes = new Set(linha.map((celula) => normalizar(paraTexto(celula))))
    return CHAVES_ESPERADAS.every((coluna) => nomes.has(coluna))
  })
}

// Mesmo formato aceito pelo TurmaDaPlanilha do backend, por exemplo "6º EF ANOS FINAIS - 12345".
const FORMATO_DA_TURMA = /^(\d+)\s*[º°o]?\s+(EF|EM)\s+(.+?)\s*-\s*(\d+)$/i

// Aceita "20,93", "20.93" e "20,93%", como o backend. Devolve undefined se não for número.
function numero(texto: string): number | undefined {
  const limpo = texto.trim().replace('%', '').replace(',', '.')
  const valor = Number(limpo)
  return limpo !== '' && Number.isFinite(valor) ? valor : undefined
}

// Valores da linha já pelas chaves normalizadas. Devolve o primeiro problema, na mesma ordem e com o mesmo texto do
// LeitorDePlanilha do backend.
function problemaDaLinha(valor: (chave: string) => string): string | undefined {
  const turma = valor('turma')
  if (!FORMATO_DA_TURMA.test(turma)) return `turma em formato inesperado: "${turma}"`
  const id = valor('idsimade')
  if (id === '') return 'ID SIMADE vazio'
  if (!/^\d+$/.test(id)) return `ID SIMADE deve ter só números: "${id}"`
  if (valor('estudante') === '') return 'nome do estudante vazio'

  const presenca = numero(valor('%depresenca'))
  if (presenca === undefined) return `% de presença inválido: "${valor('%depresenca')}"`
  if (presenca < 0 || presenca > 100) return `% de presença fora do intervalo de 0 a 100: ${presenca}`

  const faltas = numero(valor('faltas'))
  if (faltas === undefined) return `faltas inválido: "${valor('faltas')}"`
  if (faltas < 0 || !Number.isInteger(faltas)) return `faltas deve ser um número inteiro maior ou igual a zero: ${faltas}`
  return undefined
}

// Mesmo critério do backend: um aluno repetido vale pela última linha, e as anteriores são descartadas com aviso.
function marcarDuplicados(ids: (string | undefined)[], numeros: number[], problemas: Record<number, string>) {
  const ultimaPosicao = new Map<string, number>()
  ids.forEach((id, indice) => {
    if (id === undefined) return
    const anterior = ultimaPosicao.get(id)
    if (anterior !== undefined) {
      problemas[anterior] = `ID SIMADE ${id} aparece de novo na linha ${numeros[indice]}; vale a última ocorrência`
    }
    ultimaPosicao.set(id, indice)
  })
}

// Todo .xlsx é um arquivo ZIP, que começa com "PK\x03\x04". Renomear outro arquivo para .xlsx não passa daqui.
async function pareceXlsx(arquivo: File): Promise<boolean> {
  const inicio = new Uint8Array(await arquivo.slice(0, 4).arrayBuffer())
  return inicio[0] === 0x50 && inicio[1] === 0x4b && inicio[2] === 0x03 && inicio[3] === 0x04
}

const PLANILHA_INVALIDA = 'O arquivo não é uma planilha .xlsx válida.'

// A biblioteca de Excel é grande, então só é carregada quando necessária.
async function lerExcel(arquivo: File): Promise<Tabela> {
  if (!(await pareceXlsx(arquivo))) throw new Error(PLANILHA_INVALIDA)

  const { read, utils } = await import('xlsx')
  let matriz: unknown[][]
  let primeiraLinha = 0 // a área usada da aba pode não começar na linha 1
  try {
    const planilha = read(await arquivo.arrayBuffer(), { cellDates: true })
    const primeiraAba = planilha.Sheets[planilha.SheetNames[0]]
    if (primeiraAba['!ref']) primeiraLinha = utils.decode_range(primeiraAba['!ref']).s.r
    matriz = utils.sheet_to_json<unknown[]>(primeiraAba, { header: 1, defval: '', blankrows: true })
  } catch {
    throw new Error(PLANILHA_INVALIDA)
  }

  const achado = posicaoDoCabecalho(matriz)
  const cabecalho = Math.max(achado, 0)
  const nomes = (matriz[cabecalho] ?? []).map((celula, indice) => paraTexto(celula).trim() || `Coluna ${indice + 1}`)
  const chaves = nomes.map(normalizar)

  // Com o cabeçalho reconhecido, mostra só as colunas que a importação usa; outras (listas auxiliares, colunas
  // vazias) ficam de fora para não parecerem parte da importação. Sem cabeçalho reconhecido, mostra tudo.
  const posicoes = nomes
    .map((_, indice) => indice)
    .filter((indice) => achado < 0 || CHAVES_ESPERADAS.includes(chaves[indice]))

  const linhas: Linha[] = []
  const numeros: number[] = []
  const problemas: Record<number, string> = {}
  const turmas = new Set<string>()
  // ID de cada linha válida (undefined nas inválidas), para achar os duplicados depois.
  const idsValidos: (string | undefined)[] = []

  matriz.slice(cabecalho + 1).forEach((celulas, deslocamento) => {
    if (!posicoes.some((indice) => paraTexto(celulas[indice]).trim() !== '')) return
    const indiceDaLinha = linhas.length
    linhas.push(Object.fromEntries(posicoes.map((indice) => [nomes[indice], paraTexto(celulas[indice])])))
    numeros.push(primeiraLinha + cabecalho + deslocamento + 2)
    idsValidos.push(undefined)

    if (achado < 0) return
    const valor = (chave: string) => paraTexto(celulas[chaves.indexOf(chave)]).trim()
    const problema = problemaDaLinha(valor)
    if (problema) {
      problemas[indiceDaLinha] = problema
    } else {
      turmas.add(valor('turma'))
      idsValidos[indiceDaLinha] = valor('idsimade')
    }
  })

  marcarDuplicados(idsValidos, numeros, problemas)
  if (linhas.length === 0) throw new Error('Nenhum registro encontrado no arquivo.')
  return { colunas: posicoes.map((i) => nomes[i]), linhas, numeros, problemas, cabecalhoEncontrado: achado >= 0, turmas: turmas.size }
}

export function lerArquivo(arquivo: File): Promise<Tabela> {
  const motivo = motivoDaRecusa(arquivo)
  if (motivo) return Promise.reject(new Error(`Arquivo recusado: ${motivo}.`))
  return lerExcel(arquivo)
}
