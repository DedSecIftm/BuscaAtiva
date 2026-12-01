import type { Tabela, TipoArquivo } from './lerArquivo.ts'

interface Base {
  id: string
  arquivo: File
  tipo: TipoArquivo
}

export type ArquivoCarregado =
  | (Base & { status: 'lendo' })
  | (Base & { status: 'pronto'; tabela: Tabela })
  // Quando o arquivo foi lido mas não pode ser importado (ex.: sem o cabeçalho), a tabela ainda vai para a prévia.
  | (Base & { status: 'erro'; erro: string; tabela?: Tabela })
