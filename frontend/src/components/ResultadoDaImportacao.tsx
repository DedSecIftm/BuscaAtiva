import Alert from '@mui/material/Alert'
import AlertTitle from '@mui/material/AlertTitle'
import IconButton from '@mui/material/IconButton'
import CloseIcon from '@mui/icons-material/Close'
import type { ResultadoDaImportacao as Resultado } from '../importacao/api.ts'
import RelatorioDaImportacao from './RelatorioDaImportacao.tsx'

export type ResultadoDoArquivo = { nome: string } & ({ resultado: Resultado } | { falha: string })

// Resultado do envio de um arquivo: o relatório, se o servidor importou, ou o motivo da recusa.
function ResultadoDaImportacao({ item, onFechar }: { item: ResultadoDoArquivo; onFechar: () => void }) {
  if ('falha' in item) {
    return (
      <Alert severity="error" onClose={onFechar}>
        <AlertTitle sx={{ wordBreak: 'break-all' }}>{item.nome}</AlertTitle>
        {item.falha}
      </Alert>
    )
  }

  return (
    <RelatorioDaImportacao
      resultado={item.resultado}
      acao={
        <IconButton aria-label="Fechar relatório" onClick={onFechar} size="small">
          <CloseIcon />
        </IconButton>
      }
    />
  )
}

export default ResultadoDaImportacao
