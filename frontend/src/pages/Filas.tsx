import { useCallback, useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Badge from '@mui/material/Badge'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import IconButton from '@mui/material/IconButton'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Tab from '@mui/material/Tab'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableContainer from '@mui/material/TableContainer'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import Tabs from '@mui/material/Tabs'
import Tooltip from '@mui/material/Tooltip'
import Typography from '@mui/material/Typography'
import PersonAddAltOutlinedIcon from '@mui/icons-material/PersonAddAltOutlined'
import PlaylistRemoveOutlinedIcon from '@mui/icons-material/PlaylistRemoveOutlined'
import ReplayOutlinedIcon from '@mui/icons-material/ReplayOutlined'
import DetalhesAluno from '../components/DetalhesAluno.tsx'
import Paginador from '../components/Paginador.tsx'
import { paginaVazia } from '../comum/paginacao.ts'
import type { Pagina } from '../comum/paginacao.ts'
import { buscarAluno } from '../alunos/api.ts'
import type { Aluno } from '../alunos/tipos.ts'
import { listarPendencias, reenfileirar, removerDaFila, resumoDasFilas } from '../filas/api.ts'
import { FILAS } from '../filas/tipos.ts'
import type { Pendencia, ResumoDasFilas, StatusDaPendencia } from '../filas/tipos.ts'

const dataHora = (iso: string) => new Date(iso).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' })

function Filas() {
  const [status, setStatus] = useState<StatusDaPendencia>('AGUARDANDO_RESPONSAVEL')
  const [dados, setDados] = useState<Pagina<Pendencia>>(paginaVazia)
  const [pagina, setPagina] = useState(0)
  const itens = dados.itens
  const [resumo, setResumo] = useState<ResumoDasFilas | null>(null)
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState<string | null>(null)
  const [erroDeAcao, setErroDeAcao] = useState<string | null>(null)
  const [alunoAberto, setAlunoAberto] = useState<Aluno | null>(null)

  const carregar = useCallback((fila: StatusDaPendencia, numero: number) => {
    Promise.all([listarPendencias(fila, numero), resumoDasFilas()])
      .then(([lista, contagem]) => {
        // Se a última página esvaziou (último item retirado), volta uma página.
        if (lista.itens.length === 0 && lista.pagina > 0) setPagina(Math.max(lista.totalDePaginas - 1, 0))
        else setDados(lista)
        setResumo(contagem)
        setErro(null)
      })
      .catch((e: Error) => setErro(e.message))
      .finally(() => setCarregando(false))
  }, [])

  // Recarrega ao trocar de fila ou de página e a cada 15 s, já que o processamento anda em segundo plano.
  useEffect(() => {
    carregar(status, pagina)
    const temporizador = window.setInterval(() => carregar(status, pagina), 15000)
    return () => window.clearInterval(temporizador)
  }, [status, pagina, carregar])

  function trocarFila(nova: StatusDaPendencia) {
    setCarregando(true)
    setErroDeAcao(null)
    setPagina(0)
    setStatus(nova)
  }

  function mudarPagina(nova: number) {
    setCarregando(true)
    setPagina(nova)
  }

  async function agir(acao: () => Promise<unknown>) {
    setErroDeAcao(null)
    try {
      await acao()
      carregar(status, pagina)
    } catch (e) {
      setErroDeAcao((e as Error).message)
    }
  }

  function retirar(item: Pendencia) {
    if (!window.confirm(`Retirar ${item.nomeDoAluno} da fila? Se ele continuar na planilha, volta na próxima importação.`)) return
    agir(() => removerDaFila(item.id))
  }

  async function abrirAluno(item: Pendencia) {
    setErroDeAcao(null)
    try {
      setAlunoAberto(await buscarAluno(item.idDoAluno))
    } catch (e) {
      setErroDeAcao((e as Error).message)
    }
  }

  function fecharAluno() {
    setAlunoAberto(null)
    carregar(status, pagina)
  }

  const fila = FILAS.find((f) => f.status === status)!

  function acoes(item: Pendencia) {
    return (
      <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>
        {item.status === 'AGUARDANDO_RESPONSAVEL' && (
          <Tooltip title="Cadastrar responsável">
            <IconButton aria-label={`Cadastrar responsável de ${item.nomeDoAluno}`} onClick={() => abrirAluno(item)}>
              <PersonAddAltOutlinedIcon />
            </IconButton>
          </Tooltip>
        )}
        {item.status === 'FALHOU' && (
          <Tooltip title="Tentar de novo">
            <IconButton aria-label={`Tentar de novo ${item.nomeDoAluno}`} onClick={() => agir(() => reenfileirar(item.id))}>
              <ReplayOutlinedIcon />
            </IconButton>
          </Tooltip>
        )}
        <Tooltip title="Retirar da fila">
          <IconButton aria-label={`Retirar ${item.nomeDoAluno} da fila`} onClick={() => retirar(item)}>
            <PlaylistRemoveOutlinedIcon />
          </IconButton>
        </Tooltip>
      </TableCell>
    )
  }

  function conteudo() {
    if (carregando) {
      return (
        <Box sx={{ display: 'flex', justifyContent: 'center', p: 4 }}>
          <CircularProgress aria-label="Carregando fila" />
        </Box>
      )
    }
    if (erro) {
      return (
        <Alert severity="error" action={<Button color="inherit" onClick={() => carregar(status, pagina)}>Tentar novamente</Button>}>
          {erro}
        </Alert>
      )
    }
    if (itens.length === 0) {
      return (
        <Paper variant="outlined" sx={{ p: 4, textAlign: 'center' }}>
          <Typography color="text.secondary">Nenhum aluno nesta fila.</Typography>
        </Paper>
      )
    }
    return (
      <TableContainer component={Paper} variant="outlined">
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Aluno</TableCell>
              <TableCell>Turma</TableCell>
              <TableCell align="right">Faltas</TableCell>
              <TableCell align="right">Presença</TableCell>
              <TableCell>{status === 'FALHOU' ? 'Motivo' : 'Atualizado em'}</TableCell>
              <TableCell align="right">Ações</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {itens.map((item) => (
              <TableRow key={item.id} hover>
                <TableCell>
                  {item.nomeDoAluno}
                  <Typography variant="body2" color="text.secondary">
                    {item.idDoAluno}
                  </Typography>
                </TableCell>
                <TableCell>{item.idTurma}</TableCell>
                <TableCell align="right">{item.faltas}</TableCell>
                <TableCell align="right">{item.percentualPresenca}%</TableCell>
                <TableCell>
                  {item.status === 'FALHOU' ? (
                    <>
                      <Typography variant="body2" color="error">
                        {item.erro ?? 'Falha sem detalhes.'}
                      </Typography>
                      {item.etapasConcluidas.length > 0 && (
                        <Typography variant="body2" color="text.secondary">
                          Já concluído: {item.etapasConcluidas.join(', ')}
                        </Typography>
                      )}
                    </>
                  ) : (
                    dataHora(item.atualizadoEm)
                  )}
                </TableCell>
                {acoes(item)}
              </TableRow>
            ))}
          </TableBody>
        </Table>
        <Paginador total={dados.total} pagina={dados.pagina} onMudar={mudarPagina} />
      </TableContainer>
    )
  }

  return (
    <Stack spacing={3}>
      <Typography variant="h4" component="h1" sx={{ fontWeight: 700 }}>
        Filas de envio
      </Typography>
      <Tabs value={status} onChange={(_, valor: StatusDaPendencia) => trocarFila(valor)} variant="scrollable" allowScrollButtonsMobile>
        {FILAS.map((f) => (
          <Tab
            key={f.status}
            value={f.status}
            label={
              <Badge badgeContent={resumo?.[f.status] ?? 0} color={f.status === 'FALHOU' ? 'error' : 'primary'} max={9999} showZero sx={{ pr: 3 }}>
                {f.rotulo}
              </Badge>
            }
          />
        ))}
      </Tabs>
      <Typography color="text.secondary">{fila.descricao}</Typography>
      {erroDeAcao && (
        <Alert severity="error" onClose={() => setErroDeAcao(null)}>
          {erroDeAcao}
        </Alert>
      )}
      {conteudo()}
      {alunoAberto && <DetalhesAluno aluno={alunoAberto} onFechar={fecharAluno} onQuantidade={() => {}} />}
    </Stack>
  )
}

export default Filas
