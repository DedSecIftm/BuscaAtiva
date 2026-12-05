import TablePagination from '@mui/material/TablePagination'
import { TAMANHO_DA_PAGINA } from '../comum/paginacao.ts'

interface Props {
  total: number
  /** Página atual, a partir de 0. */
  pagina: number
  onMudar: (pagina: number) => void
}

function Paginador({ total, pagina, onMudar }: Props) {
  return (
    <TablePagination
      component="div"
      count={total}
      page={pagina}
      rowsPerPage={TAMANHO_DA_PAGINA}
      rowsPerPageOptions={[TAMANHO_DA_PAGINA]}
      onPageChange={(_, nova) => onMudar(nova)}
      labelRowsPerPage="Itens por página"
      labelDisplayedRows={({ from, to, count }) => `${from}–${to} de ${count}`}
    />
  )
}

export default Paginador
