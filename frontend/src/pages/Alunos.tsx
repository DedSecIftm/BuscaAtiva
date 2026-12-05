import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import CircularProgress from '@mui/material/CircularProgress'
import IconButton from '@mui/material/IconButton'
import MenuItem from '@mui/material/MenuItem'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableContainer from '@mui/material/TableContainer'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import TextField from '@mui/material/TextField'
import Tooltip from '@mui/material/Tooltip'
import Typography from '@mui/material/Typography'
import AddIcon from '@mui/icons-material/Add'
import BlockOutlinedIcon from '@mui/icons-material/BlockOutlined'
import EditOutlinedIcon from '@mui/icons-material/EditOutlined'
import RestoreOutlinedIcon from '@mui/icons-material/RestoreOutlined'
import VisibilityOutlinedIcon from '@mui/icons-material/VisibilityOutlined'
import DetalhesAluno from '../components/DetalhesAluno.tsx'
import FormularioAluno from '../components/FormularioAluno.tsx'
import {
  atualizarAluno,
  criarAluno,
  inativarAluno,
  listarAlunos,
  listarTurmas,
  reativarAluno,
} from '../alunos/api.ts'
import type { Aluno, DadosAluno, Turma } from '../alunos/tipos.ts'

type Situacao = 'ativos' | 'inativos' | 'todos'
type Edicao = null | 'novo' | Aluno

const porNome = (a: Aluno, b: Aluno) => a.nome.localeCompare(b.nome, 'pt-BR')

function Alunos() {
  const [alunos, setAlunos] = useState<Aluno[]>([])
  const [turmas, setTurmas] = useState<Turma[]>([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState<string | null>(null)
  const [erroDeAcao, setErroDeAcao] = useState<string | null>(null)
  const [busca, setBusca] = useState('')
  const [turma, setTurma] = useState('')
  const [situacao, setSituacao] = useState<Situacao>('ativos')
  const [selecionado, setSelecionado] = useState<string | null>(null)
  const [edicao, setEdicao] = useState<Edicao>(null)

  function carregar() {
    Promise.all([listarAlunos(), listarTurmas()])
      .then(([a, t]) => {
        setAlunos(a)
        setTurmas(t)
      })
      .catch((e: Error) => setErro(e.message))
      .finally(() => setCarregando(false))
  }

  useEffect(carregar, [])

  function tentarNovamente() {
    setCarregando(true)
    setErro(null)
    carregar()
  }

  function substituir(salvo: Aluno) {
    setAlunos((atuais) => [...atuais.filter((a) => a.idDoAluno !== salvo.idDoAluno), salvo].sort(porNome))
  }

  async function salvar(dados: DadosAluno) {
    substituir(edicao === 'novo' ? await criarAluno(dados) : await atualizarAluno(dados.idDoAluno, dados))
    setEdicao(null)
  }

  async function alternarSituacao(aluno: Aluno) {
    const inativando = aluno.ativo
    const pergunta = inativando
      ? `Inativar ${aluno.nome}? Ele sai das filas, mas o histórico é mantido e você pode reativá-lo depois.`
      : `Reativar ${aluno.nome}?`
    if (!window.confirm(pergunta)) return
    setErroDeAcao(null)
    try {
      substituir(inativando ? await inativarAluno(aluno.idDoAluno) : await reativarAluno(aluno.idDoAluno))
    } catch (e) {
      setErroDeAcao((e as Error).message)
    }
  }

  const termo = busca.trim().toLowerCase()
  const filtrados = alunos.filter(
    (a) =>
      (!turma || a.turma.idTurma === turma) &&
      (situacao === 'todos' || (situacao === 'ativos') === a.ativo) &&
      `${a.nome} ${a.idDoAluno}`.toLowerCase().includes(termo),
  )
  const aluno = alunos.find((a) => a.idDoAluno === selecionado)

  function conteudo() {
    if (carregando) {
      return (
        <Box sx={{ display: 'flex', justifyContent: 'center', p: 4 }}>
          <CircularProgress aria-label="Carregando alunos" />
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
    if (filtrados.length === 0) {
      return (
        <Paper variant="outlined" sx={{ p: 4, textAlign: 'center' }}>
          <Typography color="text.secondary">
            {alunos.length === 0
              ? 'Nenhum aluno cadastrado. Cadastre um aluno ou importe uma planilha para começar.'
              : 'Nenhum aluno encontrado.'}
          </Typography>
        </Paper>
      )
    }
    return (
      <TableContainer component={Paper} variant="outlined">
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Nome</TableCell>
              <TableCell>Matrícula</TableCell>
              <TableCell>Turma</TableCell>
              <TableCell align="right">Responsáveis</TableCell>
              <TableCell>Situação</TableCell>
              <TableCell align="right">Ações</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {filtrados.map((a) => (
              <TableRow key={a.idDoAluno} hover sx={a.ativo ? undefined : { opacity: 0.65 }}>
                <TableCell>{a.nome}</TableCell>
                <TableCell>{a.idDoAluno}</TableCell>
                <TableCell>{a.turma.idTurma}</TableCell>
                <TableCell align="right">{a.quantidadeResponsaveis}</TableCell>
                <TableCell>
                  <Chip size="small" label={a.ativo ? 'Ativo' : 'Inativo'} color={a.ativo ? 'success' : 'default'} />
                </TableCell>
                <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>
                  <Tooltip title="Ver dados e responsáveis">
                    <IconButton aria-label={`Ver ${a.nome}`} onClick={() => setSelecionado(a.idDoAluno)}>
                      <VisibilityOutlinedIcon />
                    </IconButton>
                  </Tooltip>
                  <Tooltip title="Editar">
                    <IconButton aria-label={`Editar ${a.nome}`} onClick={() => setEdicao(a)}>
                      <EditOutlinedIcon />
                    </IconButton>
                  </Tooltip>
                  <Tooltip title={a.ativo ? 'Inativar' : 'Reativar'}>
                    <IconButton
                      aria-label={`${a.ativo ? 'Inativar' : 'Reativar'} ${a.nome}`}
                      onClick={() => alternarSituacao(a)}
                    >
                      {a.ativo ? <BlockOutlinedIcon /> : <RestoreOutlinedIcon />}
                    </IconButton>
                  </Tooltip>
                </TableCell>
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
          Alunos
        </Typography>
        <Button variant="contained" startIcon={<AddIcon />} onClick={() => setEdicao('novo')} disabled={carregando || !!erro}>
          Novo aluno
        </Button>
      </Stack>
      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
        <TextField label="Buscar por nome ou matrícula" value={busca} onChange={(e) => setBusca(e.target.value)} fullWidth />
        <TextField select label="Turma" value={turma} onChange={(e) => setTurma(e.target.value)} sx={{ minWidth: 180 }}>
          <MenuItem value="">Todas</MenuItem>
          {turmas.map((t) => (
            <MenuItem key={t.idTurma} value={t.idTurma}>
              {t.idTurma}
            </MenuItem>
          ))}
        </TextField>
        <TextField
          select
          label="Situação"
          value={situacao}
          onChange={(e) => setSituacao(e.target.value as Situacao)}
          sx={{ minWidth: 160 }}
        >
          <MenuItem value="ativos">Ativos</MenuItem>
          <MenuItem value="inativos">Inativos</MenuItem>
          <MenuItem value="todos">Todos</MenuItem>
        </TextField>
      </Stack>

      {erroDeAcao && (
        <Alert severity="error" onClose={() => setErroDeAcao(null)}>
          {erroDeAcao}
        </Alert>
      )}

      {conteudo()}

      {aluno && (
        <DetalhesAluno
          aluno={aluno}
          onFechar={() => setSelecionado(null)}
          onQuantidade={(id, quantidade) =>
            setAlunos((atuais) => atuais.map((a) => (a.idDoAluno === id ? { ...a, quantidadeResponsaveis: quantidade } : a)))
          }
        />
      )}

      {edicao && (
        <FormularioAluno
          inicial={
            edicao === 'novo' ? undefined : { idDoAluno: edicao.idDoAluno, nome: edicao.nome, idTurma: edicao.turma.idTurma }
          }
          turmas={turmas}
          onSalvar={salvar}
          onCancelar={() => setEdicao(null)}
        />
      )}
    </Stack>
  )
}

export default Alunos
