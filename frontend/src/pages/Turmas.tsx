import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableContainer from '@mui/material/TableContainer'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import Typography from '@mui/material/Typography'
import AddIcon from '@mui/icons-material/Add'
import FormularioTurma from '../components/FormularioTurma.tsx'
import { criarTurma, listarTurmas } from '../alunos/api.ts'
import { NIVEIS, PERIODOS } from '../alunos/tipos.ts'
import type { DadosTurma, Turma } from '../alunos/tipos.ts'

function Turmas() {
  const [turmas, setTurmas] = useState<Turma[]>([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState<string | null>(null)
  const [cadastrando, setCadastrando] = useState(false)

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

  async function salvar(dados: DadosTurma) {
    const criada = await criarTurma(dados)
    setTurmas((atuais) => [...atuais, criada].sort((a, b) => a.idTurma.localeCompare(b.idTurma, 'pt-BR', { numeric: true })))
    setCadastrando(false)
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
        <Button variant="contained" startIcon={<AddIcon />} onClick={() => setCadastrando(true)} disabled={carregando || !!erro}>
          Nova turma
        </Button>
      </Stack>
      {conteudo()}
      {cadastrando && <FormularioTurma onSalvar={salvar} onCancelar={() => setCadastrando(false)} />}
    </Stack>
  )
}

export default Turmas
