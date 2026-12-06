import { useCallback, useEffect, useState } from 'react'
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
import VisibilityOutlinedIcon from '@mui/icons-material/VisibilityOutlined'
import DetalhesDaMensagem, { dataHora } from '../components/DetalhesDaMensagem.tsx'
import Paginador from '../components/Paginador.tsx'
import { paginaVazia } from '../comum/paginacao.ts'
import type { Pagina } from '../comum/paginacao.ts'
import { listarMensagens, resumoDasMensagens } from '../mensagens/api.ts'
import { SITUACOES } from '../mensagens/tipos.ts'
import type { Mensagem, ResumoDasMensagens, StatusDaMensagem } from '../mensagens/tipos.ts'

function resumo(texto: string, limite = 90) {
  return texto.length > limite ? texto.slice(0, limite).trimEnd() + '…' : texto
}

function Mensagens() {
  const [dados, setDados] = useState<Pagina<Mensagem>>(paginaVazia)
  const [pagina, setPagina] = useState(0)
  const [busca, setBusca] = useState('')
  const [buscaAplicada, setBuscaAplicada] = useState('')
  const [status, setStatus] = useState<StatusDaMensagem | ''>('')
  const [de, setDe] = useState('')
  const [ate, setAte] = useState('')
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState<string | null>(null)
  const [aberta, setAberta] = useState<Mensagem | null>(null)
  const [totais, setTotais] = useState<ResumoDasMensagens | null>(null)

  const periodoInvertido = !!de && !!ate && ate < de

  const carregar = useCallback(() => {
    if (periodoInvertido) {
      setCarregando(false)
      return
    }
    listarMensagens({ busca: buscaAplicada, status, de, ate, pagina })
      .then((p) => {
        // Se a última página esvaziou, volta uma página.
        if (p.itens.length === 0 && p.pagina > 0) setPagina(Math.max(p.totalDePaginas - 1, 0))
        else setDados(p)
        setErro(null)
      })
      .catch((e: Error) => setErro(e.message))
      .finally(() => setCarregando(false))
  }, [buscaAplicada, status, de, ate, pagina, periodoInvertido])

  useEffect(() => {
    setCarregando(true)
    carregar()
  }, [carregar])

  const carregarTotais = useCallback(() => {
    resumoDasMensagens()
      .then(setTotais)
      .catch(() => setTotais(null))
  }, [])

  useEffect(() => {
    carregarTotais()
  }, [carregarTotais])

  // Enquanto houver mensagem na fila, a lista e os contadores se atualizam sozinhos (sem piscar a tela).
  const haPendentes = (totais?.PENDENTE ?? 0) > 0
  useEffect(() => {
    if (!haPendentes) return
    const t = window.setInterval(() => {
      carregar()
      carregarTotais()
    }, 5000)
    return () => window.clearInterval(t)
  }, [haPendentes, carregar, carregarTotais])

  // A busca por aluno só vai ao servidor depois que a pessoa para de digitar.
  useEffect(() => {
    const temporizador = window.setTimeout(() => {
      setBuscaAplicada(busca)
      setPagina(0)
    }, 400)
    return () => window.clearTimeout(temporizador)
  }, [busca])

  function filtrar<T>(definir: (valor: T) => void) {
    return (valor: T) => {
      definir(valor)
      setPagina(0)
    }
  }

  function atualizada(nova: Mensagem) {
    setAberta(nova)
    carregarTotais()
    setDados((atual) => ({ ...atual, itens: atual.itens.map((m) => (m.id === nova.id ? nova : m)) }))
  }

  const semFiltros = !buscaAplicada && !status && !de && !ate

  function conteudo() {
    if (carregando) {
      return (
        <Box sx={{ display: 'flex', justifyContent: 'center', p: 4 }}>
          <CircularProgress aria-label="Carregando mensagens" />
        </Box>
      )
    }
    if (erro) {
      return (
        <Alert
          severity="error"
          action={
            <Button
              color="inherit"
              onClick={() => {
                setCarregando(true)
                carregar()
              }}
            >
              Tentar novamente
            </Button>
          }
        >
          {erro}
        </Alert>
      )
    }
    if (dados.itens.length === 0) {
      return (
        <Paper variant="outlined" sx={{ p: 4, textAlign: 'center' }}>
          <Typography color="text.secondary">
            {semFiltros
              ? 'Nenhuma mensagem registrada ainda. Elas aparecem aqui depois que você autoriza um envio em "Preparar envio".'
              : 'Nenhuma mensagem encontrada com esses filtros.'}
          </Typography>
        </Paper>
      )
    }
    return (
      <TableContainer component={Paper} variant="outlined">
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Registrada em</TableCell>
              <TableCell>Aluno</TableCell>
              <TableCell>Destinatário</TableCell>
              <TableCell>Cenário</TableCell>
              <TableCell>Mensagem</TableCell>
              <TableCell>Situação</TableCell>
              <TableCell align="right">Detalhes</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {dados.itens.map((m) => {
              const situacao = SITUACOES[m.status]
              return (
                <TableRow key={m.id} hover>
                  <TableCell sx={{ whiteSpace: 'nowrap' }}>{dataHora(m.criadoEm)}</TableCell>
                  <TableCell>
                    {m.nomeDoAluno}
                    <Typography variant="body2" color="text.secondary">
                      {m.idDoAluno} · {m.idTurma}
                    </Typography>
                  </TableCell>
                  <TableCell>
                    {m.destinatario ? (
                      <>
                        {m.destinatario.nome}
                        <Typography variant="body2" color="text.secondary">
                          {m.destinatario.grauParentesco} · {m.destinatario.telefone}
                        </Typography>
                      </>
                    ) : (
                      <Typography variant="body2" color="text.secondary">
                        Não registrado
                      </Typography>
                    )}
                  </TableCell>
                  <TableCell>{m.nomeDaRegra}</TableCell>
                  <TableCell sx={{ maxWidth: 320 }}>{resumo(m.conteudo)}</TableCell>
                  <TableCell>
                    <Chip size="small" label={situacao.rotulo} color={situacao.cor} />
                    {m.erroDeEnvio && (
                      <Typography variant="caption" color={m.status === 'FALHA' ? 'error' : 'warning.main'} sx={{ display: 'block', maxWidth: 220 }}>
                        {m.erroDeEnvio}
                      </Typography>
                    )}
                  </TableCell>
                  <TableCell align="right">
                    <Tooltip title="Ver detalhes">
                      <IconButton aria-label={`Ver mensagem de ${m.nomeDoAluno}`} onClick={() => setAberta(m)}>
                        <VisibilityOutlinedIcon />
                      </IconButton>
                    </Tooltip>
                  </TableCell>
                </TableRow>
              )
            })}
          </TableBody>
        </Table>
        <Paginador total={dados.total} pagina={dados.pagina} onMudar={setPagina} />
      </TableContainer>
    )
  }

  return (
    <Stack spacing={3}>
      <Typography variant="h4" component="h1" sx={{ fontWeight: 700 }}>
        Mensagens
      </Typography>
      {totais && (
        <Stack direction="row" spacing={1} useFlexGap sx={{ flexWrap: 'wrap' }} aria-label="Mensagens por situação">
          {(Object.keys(SITUACOES) as StatusDaMensagem[]).map((s) => (
            <Chip
              key={s}
              label={`${SITUACOES[s].rotulo}: ${totais[s]}`}
              color={SITUACOES[s].cor}
              variant={status === s ? 'filled' : 'outlined'}
              onClick={() => filtrar(setStatus)(status === s ? '' : s)}
            />
          ))}
        </Stack>
      )}
      <Stack direction={{ xs: 'column', md: 'row' }} spacing={2}>
        <TextField label="Aluno (nome ou matrícula)" value={busca} onChange={(e) => setBusca(e.target.value)} fullWidth />
        <TextField
          select
          label="Situação"
          value={status}
          onChange={(e) => filtrar(setStatus)(e.target.value as StatusDaMensagem | '')}
          sx={{ minWidth: 170 }}
        >
          <MenuItem value="">Todas</MenuItem>
          {(Object.keys(SITUACOES) as StatusDaMensagem[]).map((s) => (
            <MenuItem key={s} value={s}>
              {SITUACOES[s].rotulo}
            </MenuItem>
          ))}
        </TextField>
        <TextField
          type="date"
          label="De"
          value={de}
          onChange={(e) => filtrar(setDe)(e.target.value)}
          slotProps={{ inputLabel: { shrink: true } }}
          sx={{ minWidth: 160 }}
        />
        <TextField
          type="date"
          label="Até"
          value={ate}
          onChange={(e) => filtrar(setAte)(e.target.value)}
          error={periodoInvertido}
          helperText={periodoInvertido ? 'A data final é anterior à inicial.' : undefined}
          slotProps={{ inputLabel: { shrink: true } }}
          sx={{ minWidth: 160 }}
        />
      </Stack>
      {conteudo()}
      {aberta && <DetalhesDaMensagem mensagem={aberta} onFechar={() => setAberta(null)} onAtualizada={atualizada} />}
    </Stack>
  )
}

export default Mensagens
