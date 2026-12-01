import { useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import FormControlLabel from '@mui/material/FormControlLabel'
import Stack from '@mui/material/Stack'
import Switch from '@mui/material/Switch'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableContainer from '@mui/material/TableContainer'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import Tooltip from '@mui/material/Tooltip'
import Typography from '@mui/material/Typography'
import useMediaQuery from '@mui/material/useMediaQuery'
import { alpha, useTheme } from '@mui/material/styles'
import WarningAmberIcon from '@mui/icons-material/WarningAmber'
import { dataDeModificacao, formatarTamanho } from '../importacao/lerArquivo.ts'
import type { ArquivoCarregado } from '../importacao/tipos.ts'

const LIMITE_LINHAS = 100

function Informacao({ rotulo, valor }: { rotulo: string; valor: string | number }) {
  return (
    <Box>
      <Typography variant="caption" color="text.secondary">
        {rotulo}
      </Typography>
      <Typography sx={{ fontWeight: 600 }}>{valor}</Typography>
    </Box>
  )
}

interface Props {
  item: ArquivoCarregado
  onFechar: () => void
  // Tira o arquivo da lista: a importação dele é cancelada antes de começar.
  onCancelar?: () => void
  // Ausente quando o arquivo não pode ser importado agora.
  onImportar?: () => void
}

function PreviaDoArquivo({ item, onFechar, onCancelar, onImportar }: Props) {
  const tema = useTheme()
  const telaPequena = useMediaQuery(tema.breakpoints.down('sm'))
  const [soProblemas, setSoProblemas] = useState(false)
  if (item.status === 'lendo' || !item.tabela) return null

  const { tabela, arquivo } = item
  const total = tabela.linhas.length
  const comProblema = Object.keys(tabela.problemas).length
  const indices = tabela.linhas.map((_, i) => i).filter((i) => !soProblemas || tabela.problemas[i])
  const visiveis = indices.slice(0, LIMITE_LINHAS)

  return (
    <Dialog open onClose={onFechar} maxWidth="lg" fullWidth fullScreen={telaPequena}>
      <DialogTitle sx={{ wordBreak: 'break-all' }}>{arquivo.name}</DialogTitle>
      <DialogContent dividers>
        <Stack direction="row" spacing={4} useFlexGap sx={{ flexWrap: 'wrap', mb: 2 }}>
          <Informacao rotulo="Tamanho" valor={formatarTamanho(arquivo.size)} />
          <Informacao rotulo="Modificado em" valor={dataDeModificacao(arquivo)} />
          <Informacao rotulo="Registros" valor={total} />
          {tabela.cabecalhoEncontrado && <Informacao rotulo="Turmas" valor={tabela.turmas} />}
          {tabela.cabecalhoEncontrado && <Informacao rotulo="Linhas com problema" valor={comProblema} />}
        </Stack>

        {item.status === 'erro' && (
          <Alert severity="error" sx={{ mb: 2 }}>
            {item.erro} Este arquivo não pode ser importado.
          </Alert>
        )}
        {comProblema > 0 && (
          <Alert
            severity="warning"
            sx={{ mb: 2 }}
            action={
              <FormControlLabel
                control={<Switch size="small" checked={soProblemas} onChange={(e) => setSoProblemas(e.target.checked)} />}
                label="Só as com problema"
                sx={{ mr: 0 }}
              />
            }
          >
            {comProblema === 1
              ? '1 linha tem problema e será ignorada na importação.'
              : `${comProblema} linhas têm problema e serão ignoradas na importação.`}{' '}
            As demais serão importadas normalmente.
          </Alert>
        )}

        <Typography color="text.secondary" sx={{ mb: 1 }}>
          {indices.length > LIMITE_LINHAS
            ? `Mostrando as ${LIMITE_LINHAS} primeiras de ${indices.length} linhas.`
            : `${indices.length} ${indices.length === 1 ? 'linha' : 'linhas'}.`}
        </Typography>
        <TableContainer sx={{ maxHeight: { sm: 440 } }}>
          <Table stickyHeader size="small">
            <TableHead>
              <TableRow>
                <TableCell sx={{ fontWeight: 700 }}>Linha</TableCell>
                {tabela.colunas.map((coluna) => (
                  <TableCell key={coluna} sx={{ fontWeight: 700, whiteSpace: 'nowrap' }}>
                    {coluna}
                  </TableCell>
                ))}
              </TableRow>
            </TableHead>
            <TableBody>
              {visiveis.map((indice) => {
                const problema = tabela.problemas[indice]
                const linha = tabela.linhas[indice]
                return (
                  <TableRow
                    key={indice}
                    hover
                    sx={problema ? { bgcolor: alpha(tema.palette.warning.main, 0.12) } : undefined}
                  >
                    <TableCell sx={{ color: 'text.secondary', whiteSpace: 'nowrap' }}>
                      {problema ? (
                        <Tooltip title={problema}>
                          <Box component="span" sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5 }}>
                            <WarningAmberIcon color="warning" fontSize="small" aria-label={problema} />
                            {tabela.numeros[indice]}
                          </Box>
                        </Tooltip>
                      ) : (
                        tabela.numeros[indice]
                      )}
                    </TableCell>
                    {tabela.colunas.map((coluna) => (
                      <TableCell key={coluna}>{linha[coluna] ?? ''}</TableCell>
                    ))}
                  </TableRow>
                )
              })}
            </TableBody>
          </Table>
        </TableContainer>
      </DialogContent>
      <DialogActions sx={{ flexWrap: 'wrap', gap: 1 }}>
        <Button color="error" disabled={!onCancelar} onClick={onCancelar}>
          Remover arquivo
        </Button>
        <Box sx={{ flexGrow: 1 }} />
        <Button variant="outlined" onClick={onFechar}>
          Fechar
        </Button>
        {onImportar && (
          <Button variant="contained" onClick={onImportar}>
            Importar este arquivo
          </Button>
        )}
      </DialogActions>
    </Dialog>
  )
}

export default PreviaDoArquivo
