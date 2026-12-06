/** Tamanho das páginas pedidas ao servidor: poucas linhas por vez, para as telas não pesarem. */
export const TAMANHO_DA_PAGINA = 30

export interface Pagina<T> {
  itens: T[]
  pagina: number
  tamanho: number
  total: number
  totalDePaginas: number
}

export const paginaVazia = <T,>(): Pagina<T> => ({ itens: [], pagina: 0, tamanho: TAMANHO_DA_PAGINA, total: 0, totalDePaginas: 0 })
