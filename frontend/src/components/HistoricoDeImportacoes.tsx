import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Dialog from '@mui/material/Dialog'
import DialogContent from '@mui/material/DialogContent'
import IconButton from '@mui/material/IconButton'
import Paper from '@mui/material/Paper'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableContainer from '@mui/material/TableContainer'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import Typography from '@mui/material/Typography'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import CloseIcon from '@mui/icons-material/Close'
import {
  buscarImportacao,
  listarImportacoes,
  type ResultadoDaImportacao,
  type ResumoDaImportacao,
} from '../importacao/api.ts'
import { formatarPeriodo } from '../importacao/periodo.ts'
import RelatorioDaImportacao from './RelatorioDaImportacao.tsx'

type Estado<T> = { status: 'carregando' } | { status: 'pronto'; dados: T } | { status: 'erro'; erro: string }

function mensagem(erro: unknown): string {
  return erro instanceof Error ? erro.message : 'Não foi possível carregar.'
}

// Abre o relatório completo de uma importação anterior, buscado no servidor.
function DialogoDoRelatorio({ id, onFechar }: { id: string; onFechar: () => void }) {
  const telaPequena = useMediaQuery(useTheme().breakpoints.down('sm'))
  const [estado, setEstado] = useState<Estado<ResultadoDaImportacao>>({ status: 'carregando' })

  useEffect(() => {
    let ativo = true // ignora a resposta se o diálogo fechar antes de ela chegar
    buscarImportacao(id)
      .then((dados) => ativo && setEstado({ status: 'pronto', dados }))
      .catch((erro: unknown) => ativo && setEstado({ status: 'erro', erro: mensagem(erro) }))
    return () => {
      ativo = false
    }
  }, [id])

  const fechar = (
    <IconButton aria-label="Fechar relatório" onClick={onFechar} size="small">
      <CloseIcon />
    </IconButton>
  )

  return (
    <Dialog open onClose={onFechar} maxWidth="lg" fullWidth fullScreen={telaPequena}>
      <DialogContent sx={{ p: { xs: 1, sm: 2 } }}>
        {estado.status === 'carregando' && (
          <Box sx={{ display: 'flex', justifyContent: 'center', p: 4 }}>
            <CircularProgress aria-label="Carregando relatório" />
          </Box>
        )}
        {estado.status === 'erro' && (
          <Alert severity="error" action={fechar}>
            {estado.erro}
          </Alert>
        )}
        {estado.status === 'pronto' && <RelatorioDaImportacao resultado={estado.dados} acao={fechar} />}
      </DialogContent>
    </Dialog>
  )
}

interface Props {
  // Muda a cada importação concluída, para a lista ser buscada de novo.
  versao: number
}

function HistoricoDeImportacoes({ versao }: Props) {
  const [estado, setEstado] = useState<Estado<ResumoDaImportacao[]>>({ status: 'carregando' })
  const [aberta, setAberta] = useState<string | null>(null)

  useEffect(() => {
    let ativo = true
    listarImportacoes()
      .then((dados) => ativo && setEstado({ status: 'pronto', dados }))
      .catch((erro: unknown) => ativo && setEstado({ status: 'erro', erro: mensagem(erro) }))
    return () => {
      ativo = false
    }
  }, [versao])

  return (
    <Paper variant="outlined">
      <Typography variant="h6" component="h2" sx={{ px: 2, pt: 2 }}>
        Importações anteriores
      </Typography>

      {estado.status === 'carregando' && (
        <Box sx={{ p: 2 }}>
          <CircularProgress size={24} aria-label="Carregando importações" />
        </Box>
      )}
      {estado.status === 'erro' && (
        <Alert severity="error" sx={{ m: 2 }}>
          {estado.erro}
        </Alert>
      )}
      {estado.status === 'pronto' && estado.dados.length === 0 && (
        <Typography color="text.secondary" sx={{ p: 2 }}>
          Nenhuma importação feita ainda.
        </Typography>
      )}
      {estado.status === 'pronto' && estado.dados.length > 0 && (
        <TableContainer>
          <Table size="small">
            <TableHead>
              <TableRow>
                {['Importada em', 'Arquivo', 'Período', 'Importadas', 'Com erro', 'Duplicadas', ''].map((titulo) => (
                  <TableCell key={titulo} sx={{ fontWeight: 700, whiteSpace: 'nowrap' }}>
                    {titulo}
                  </TableCell>
                ))}
              </TableRow>
            </TableHead>
            <TableBody>
              {estado.dados.map((importacao) => (
                <TableRow key={importacao.id} hover>
                  <TableCell sx={{ whiteSpace: 'nowrap' }}>
                    {new Date(importacao.dataHora).toLocaleString('pt-BR', {
                      dateStyle: 'short',
                      timeStyle: 'short',
                    })}
                  </TableCell>
                  <TableCell sx={{ wordBreak: 'break-all', minWidth: 140 }}>{importacao.nomeArquivo}</TableCell>
                  <TableCell sx={{ whiteSpace: 'nowrap' }}>
                    {formatarPeriodo({ inicio: importacao.periodoInicio, fim: importacao.periodoFim })}
                  </TableCell>
                  <TableCell>
                    {importacao.linhasValidas.toLocaleString('pt-BR')} de{' '}
                    {importacao.totalDeLinhas.toLocaleString('pt-BR')}
                  </TableCell>
                  <TableCell sx={{ color: importacao.linhasComErro > 0 ? 'error.main' : undefined }}>
                    {importacao.linhasComErro.toLocaleString('pt-BR')}
                  </TableCell>
                  <TableCell>{importacao.linhasDuplicadas.toLocaleString('pt-BR')}</TableCell>
                  <TableCell align="right">
                    <Button size="small" variant="outlined" onClick={() => setAberta(importacao.id)}>
                      Ver relatório
                    </Button>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}

      {aberta && <DialogoDoRelatorio id={aberta} onFechar={() => setAberta(null)} />}
    </Paper>
  )
}

export default HistoricoDeImportacoes
