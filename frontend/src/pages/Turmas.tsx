import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import IconButton from '@mui/material/IconButton'
import Paper from '@mui/material/Paper'
import Snackbar from '@mui/material/Snackbar'
import Stack from '@mui/material/Stack'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableContainer from '@mui/material/TableContainer'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import Tooltip from '@mui/material/Tooltip'
import Typography from '@mui/material/Typography'
import AddIcon from '@mui/icons-material/Add'
import DeleteOutlinedIcon from '@mui/icons-material/DeleteOutlined'
import EditOutlinedIcon from '@mui/icons-material/EditOutlined'
import FormularioTurma from '../components/FormularioTurma.tsx'
import { atualizarTurma, criarTurma, excluirTurma, listarTurmas } from '../alunos/api.ts'
import { NIVEIS, PERIODOS } from '../alunos/tipos.ts'
import type { DadosTurma, Turma } from '../alunos/tipos.ts'
import { ehAdministrador } from '../usuarios/tipos.ts'
import { useUsuarioAtualDoContexto } from '../usuarios/useUsuarioAtual.ts'

// null = formulário fechado; 'nova' = criando; Turma = editando.
type Edicao = null | 'nova' | Turma

const porCodigo = (a: Turma, b: Turma) => a.idTurma.localeCompare(b.idTurma, 'pt-BR', { numeric: true })

const paraFormulario = (t: Turma): DadosTurma => ({
  idTurma: t.idTurma,
  ano: String(t.ano),
  nivelEscolar: t.nivelEscolar,
  tipoEnsino: t.tipoEnsino ?? '',
  periodo: t.periodo ?? '',
})

function Turmas() {
  // Editar e excluir só aparecem para ADMIN; o servidor também recusa essas ações para os demais.
  const administrador = ehAdministrador(useUsuarioAtualDoContexto().usuario)
  const [turmas, setTurmas] = useState<Turma[]>([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState<string | null>(null)
  const [edicao, setEdicao] = useState<Edicao>(null)
  const [paraExcluir, setParaExcluir] = useState<Turma | null>(null)
  const [excluindo, setExcluindo] = useState(false)
  const [aviso, setAviso] = useState<string | null>(null)

  function carregar() {
    listarTurmas()
      .then(setTurmas)
      .catch((e: Error) => setErro(e.message))
      .finally(() => setCarregando(false))
  }

  useEffect(carregar, [])

  function tentarNovamente() {
    setCarregando(true)
    setErro(null)
    carregar()
  }

  // Erros são tratados pelo formulário, que continua aberto para correção.
  async function salvar(dados: DadosTurma) {
    if (edicao === 'nova') {
      const criada = await criarTurma(dados)
      setTurmas((atuais) => [...atuais, criada].sort(porCodigo))
      setAviso('Turma cadastrada.')
    } else if (edicao) {
      const atualizada = await atualizarTurma(edicao.idTurma, dados)
      setTurmas((atuais) => atuais.map((t) => (t.idTurma === atualizada.idTurma ? atualizada : t)))
      setAviso('Turma atualizada.')
    }
    setEdicao(null)
  }

  async function excluir() {
    if (!paraExcluir) return
    setExcluindo(true)
    try {
      await excluirTurma(paraExcluir.idTurma)
      setTurmas((atuais) => atuais.filter((t) => t.idTurma !== paraExcluir.idTurma))
      setAviso('Turma excluída.')
      setParaExcluir(null)
    } catch (e) {
      setAviso(`Não foi possível excluir a turma. ${e instanceof Error ? e.message : ''}`)
      setParaExcluir(null)
    } finally {
      setExcluindo(false)
    }
  }

  function conteudo() {
    if (carregando) {
      return (
        <Box sx={{ display: 'flex', justifyContent: 'center', p: 4 }}>
          <CircularProgress aria-label="Carregando turmas" />
        </Box>
      )
    }
    if (erro) {
      return (
        <Alert severity="error" action={<Button color="inherit" onClick={tentarNovamente}>Tentar novamente</Button>}>
          {erro}
        </Alert>
      )
    }
    if (turmas.length === 0) {
      return (
        <Paper variant="outlined" sx={{ p: 4, textAlign: 'center' }}>
          <Typography color="text.secondary">Nenhuma turma cadastrada. Cadastre uma turma ou importe uma planilha.</Typography>
        </Paper>
      )
    }
    return (
      <TableContainer component={Paper} variant="outlined">
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Código</TableCell>
              <TableCell>Nível</TableCell>
              <TableCell>Ano</TableCell>
              <TableCell>Tipo de ensino</TableCell>
              <TableCell>Período</TableCell>
              {administrador && <TableCell align="right">Ações</TableCell>}
            </TableRow>
          </TableHead>
          <TableBody>
            {turmas.map((t) => (
              <TableRow key={t.idTurma} hover>
                <TableCell>{t.idTurma}</TableCell>
                <TableCell>{NIVEIS[t.nivelEscolar] ?? t.nivelEscolar}</TableCell>
                <TableCell>{t.ano}º</TableCell>
                <TableCell>{t.tipoEnsino || '—'}</TableCell>
                <TableCell>{t.periodo ? (PERIODOS[t.periodo] ?? t.periodo) : '—'}</TableCell>
                {administrador && (
                  <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>
                    <Tooltip title="Editar">
                      <IconButton size="small" aria-label={`Editar turma ${t.idTurma}`} onClick={() => setEdicao(t)}>
                        <EditOutlinedIcon fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Excluir">
                      <IconButton size="small" aria-label={`Excluir turma ${t.idTurma}`} onClick={() => setParaExcluir(t)}>
                        <DeleteOutlinedIcon fontSize="small" />
                      </IconButton>
                    </Tooltip>
                  </TableCell>
                )}
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableContainer>
    )
  }

  return (
    <Stack spacing={3}>
      <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
        <Typography variant="h4" component="h1" sx={{ fontWeight: 700 }}>
          Turmas
        </Typography>
        <Button variant="contained" startIcon={<AddIcon />} onClick={() => setEdicao('nova')} disabled={carregando || !!erro}>
          Nova turma
        </Button>
      </Stack>
      {conteudo()}
      {edicao && (
        <FormularioTurma
          inicial={edicao === 'nova' ? undefined : paraFormulario(edicao)}
          onSalvar={salvar}
          onCancelar={() => setEdicao(null)}
        />
      )}

      <Dialog open={!!paraExcluir} onClose={excluindo ? undefined : () => setParaExcluir(null)}>
        <DialogTitle>Excluir turma?</DialogTitle>
        <DialogContent>
          <Typography>
            A turma <strong>{paraExcluir?.idTurma}</strong> será removida. Só é possível excluir turmas sem alunos.
          </Typography>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setParaExcluir(null)} disabled={excluindo}>
            Cancelar
          </Button>
          <Button color="error" variant="contained" onClick={excluir} loading={excluindo}>
            Excluir
          </Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={!!aviso} autoHideDuration={5000} onClose={() => setAviso(null)} message={aviso} />
    </Stack>
  )
}

export default Turmas
