import { useCallback, useEffect, useMemo, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Checkbox from '@mui/material/Checkbox'
import Chip from '@mui/material/Chip'
import CircularProgress from '@mui/material/CircularProgress'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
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
import PersonAddAltOutlinedIcon from '@mui/icons-material/PersonAddAltOutlined'
import VisibilityOutlinedIcon from '@mui/icons-material/VisibilityOutlined'
import FormularioResponsavel from '../components/FormularioResponsavel.tsx'
import RevisaoDoEnvio from '../components/RevisaoDoEnvio.tsx'
import { criarResponsavel } from '../alunos/api.ts'
import { gerarPrevias, listarIrregulares, listarModelosAtivos } from '../envio/api.ts'
import { dataBr, numeroBr, seEnquadraNoModelo, semResponsavel } from '../envio/tipos.ts'
import type { Irregular, Irregulares, ModeloDeMensagem, Previa } from '../envio/tipos.ts'
import { listarImportacoes } from '../importacao/api.ts'
import type { ResumoDaImportacao } from '../importacao/api.ts'
import type { DadosResponsavel } from '../alunos/tipos.ts'

function mensagemDe(erro: unknown): string {
  return erro instanceof Error ? erro.message : 'Ocorreu um erro inesperado.'
}

const dataHora = (iso: string) => new Date(iso).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' })

interface Revisao {
  idModelo: string
  titulo: string
  ids: string[]
}

function PrepararEnvio() {
  const [importacoes, setImportacoes] = useState<ResumoDaImportacao[]>([])
  const [idImportacao, setIdImportacao] = useState<string>('')
  const [dados, setDados] = useState<Irregulares | null>(null)
  const [modelos, setModelos] = useState<ModeloDeMensagem[]>([])
  const [idModelo, setIdModelo] = useState('')
  // A seleção fica aqui, fora da lista, para sobreviver ao recarregamento depois de cadastrar um responsável.
  const [selecionados, setSelecionados] = useState<Set<string>>(new Set())
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState<string | null>(null)
  const [cadastrando, setCadastrando] = useState<Irregular | null>(null)
  // Quando o cadastro foi aberto pelo resumo, ao salvar segue para o próximo aluno selecionado sem responsável.
  const [emSequencia, setEmSequencia] = useState(false)
  const [previaIndividual, setPreviaIndividual] = useState<{ aluno: Irregular; previa: Previa | null; erro: string | null } | null>(
    null,
  )
  const [revisao, setRevisao] = useState<Revisao | null>(null)

  const modelo = modelos.find((m) => m.id === idModelo)

  const carregar = useCallback(async (id?: string) => {
    try {
      setDados(await listarIrregulares(id))
      setErro(null)
    } catch (e) {
      setErro(mensagemDe(e))
    }
  }, [])

  useEffect(() => {
    let ativo = true
    Promise.all([listarImportacoes(), listarModelosAtivos(), listarIrregulares()])
      .then(([lista, ativos, irregulares]) => {
        if (!ativo) return
        setImportacoes(lista)
        setModelos(ativos)
        setDados(irregulares)
        setIdImportacao(irregulares.importacao?.id ?? '')
      })
      .catch((e: unknown) => ativo && setErro(mensagemDe(e)))
      .finally(() => ativo && setCarregando(false))
    return () => {
      ativo = false
    }
  }, [])

  const alunos = useMemo(() => dados?.alunos ?? [], [dados])
  const elegiveis = useMemo(() => alunos.filter((a) => seEnquadraNoModelo(a, modelo)), [alunos, modelo])
  // Só conta quem está na lista (e se enquadra no modelo escolhido), mesmo que a seleção guarde outros.
  const escolhidos = useMemo(() => elegiveis.filter((a) => selecionados.has(a.idDoAluno)), [elegiveis, selecionados])
  const comResponsavel = escolhidos.filter((a) => !semResponsavel(a))
  const faltamResponsavel = escolhidos.filter(semResponsavel)

  function alternar(id: string) {
    setSelecionados((atuais) => {
      const novo = new Set(atuais)
      if (!novo.delete(id)) novo.add(id)
      return novo
    })
  }

  function alternarTodos() {
    const todosMarcados = elegiveis.length > 0 && elegiveis.every((a) => selecionados.has(a.idDoAluno))
    setSelecionados((atuais) => {
      const novo = new Set(atuais)
      elegiveis.forEach((a) => (todosMarcados ? novo.delete(a.idDoAluno) : novo.add(a.idDoAluno)))
      return novo
    })
  }

  async function trocarImportacao(id: string) {
    setIdImportacao(id)
    setSelecionados(new Set())
    setCarregando(true)
    await carregar(id)
    setCarregando(false)
  }

  async function salvarResponsavel(d: DadosResponsavel) {
    if (!cadastrando) return
    await criarResponsavel(cadastrando.idDoAluno, d)
    const cadastrado = cadastrando.idDoAluno
    const atualizado = await listarIrregulares(idImportacao || undefined)
    setDados(atualizado)
    const proximo = emSequencia
      ? atualizado.alunos.find(
          (a) => a.idDoAluno !== cadastrado && selecionados.has(a.idDoAluno) && semResponsavel(a) && seEnquadraNoModelo(a, modelo),
        )
      : undefined
    setCadastrando(proximo ?? null)
    if (!proximo) setEmSequencia(false)
  }

  async function abrirPrevia(aluno: Irregular) {
    setPreviaIndividual({ aluno, previa: null, erro: null })
    try {
      const [previa] = await gerarPrevias(idModelo, [aluno.idDoAluno])
      setPreviaIndividual({ aluno, previa, erro: null })
    } catch (e) {
      setPreviaIndividual({ aluno, previa: null, erro: mensagemDe(e) })
    }
  }

  function concluido() {
    setRevisao(null)
    setSelecionados(new Set())
    void carregar(idImportacao || undefined)
  }

  const todosMarcados = elegiveis.length > 0 && elegiveis.every((a) => selecionados.has(a.idDoAluno))
  const algunsMarcados = elegiveis.some((a) => selecionados.has(a.idDoAluno))

  function corpo() {
    if (carregando) {
      return (
        <Box sx={{ display: 'flex', justifyContent: 'center', p: 4 }}>
          <CircularProgress aria-label="Carregando alunos" />
        </Box>
      )
    }
    if (erro) {
      return (
        <Alert severity="error" action={<Button color="inherit" onClick={() => void trocarImportacao(idImportacao)}>Tentar novamente</Button>}>
          {erro}
        </Alert>
      )
    }
    if (!dados?.importacao) {
      return (
        <Paper variant="outlined" sx={{ p: 4, textAlign: 'center' }}>
          <Typography color="text.secondary">Nenhuma frequência importada ainda. Importe uma planilha para começar.</Typography>
        </Paper>
      )
    }
    if (alunos.length === 0) {
      return (
        <Paper variant="outlined" sx={{ p: 4, textAlign: 'center' }}>
          <Typography color="text.secondary">
            Nenhum aluno dessa importação está na fila de envio (ou se enquadra nas regras de irregularidade ativas).
          </Typography>
        </Paper>
      )
    }
    return (
      <TableContainer component={Paper} variant="outlined">
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell padding="checkbox">
                <Checkbox
                  checked={todosMarcados}
                  indeterminate={!todosMarcados && algunsMarcados}
                  onChange={alternarTodos}
                  disabled={elegiveis.length === 0}
                  slotProps={{ input: { 'aria-label': 'Selecionar todos os alunos' } }}
                />
              </TableCell>
              <TableCell>Aluno</TableCell>
              <TableCell align="right">Faltas</TableCell>
              <TableCell align="right">Presença</TableCell>
              <TableCell>Regras</TableCell>
              <TableCell>Responsável</TableCell>
              <TableCell align="right">Ações</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {alunos.map((a) => {
              const elegivel = seEnquadraNoModelo(a, modelo)
              const sem = semResponsavel(a)
              return (
                <TableRow
                  key={a.idDoAluno}
                  hover
                  selected={elegivel && selecionados.has(a.idDoAluno)}
                  sx={{ opacity: elegivel ? 1 : 0.5, ...(sem && { backgroundColor: 'rgba(211, 47, 47, 0.06)' }) }}
                >
                  <TableCell padding="checkbox">
                    <Checkbox
                      checked={elegivel && selecionados.has(a.idDoAluno)}
                      disabled={!elegivel}
                      onChange={() => alternar(a.idDoAluno)}
                      slotProps={{ input: { 'aria-label': `Selecionar ${a.nome}` } }}
                    />
                  </TableCell>
                  <TableCell>
                    <Typography variant="body2" sx={{ fontWeight: 600 }}>
                      {a.nome}
                    </Typography>
                    <Typography variant="caption" color="text.secondary">
                      {a.idTurma}
                    </Typography>
                  </TableCell>
                  <TableCell align="right">{a.faltas}</TableCell>
                  <TableCell align="right">{numeroBr(a.percentualPresenca)}%</TableCell>
                  <TableCell>
                    <Stack direction="row" spacing={0.5} sx={{ flexWrap: 'wrap', rowGap: 0.5 }}>
                      {a.regras.map((r) => (
                        <Chip key={r.id} size="small" variant="outlined" label={r.nome} />
                      ))}
                    </Stack>
                  </TableCell>
                  <TableCell>
                    {!elegivel ? (
                      <Typography variant="caption" color="text.secondary">
                        Fora da regra do modelo
                      </Typography>
                    ) : sem ? (
                      <Chip size="small" color="error" label="Sem responsável" />
                    ) : (
                      <Chip size="small" color="success" variant="outlined" label="Cadastrado" />
                    )}
                  </TableCell>
                  <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>
                    {sem && (
                      <Tooltip title="Cadastrar responsável">
                        <IconButton
                          aria-label={`Cadastrar responsável de ${a.nome}`}
                          onClick={() => {
                            setEmSequencia(false)
                            setCadastrando(a)
                          }}
                        >
                          <PersonAddAltOutlinedIcon />
                        </IconButton>
                      </Tooltip>
                    )}
                    <Tooltip title={!modelo ? 'Escolha um modelo para pré-visualizar' : 'Pré-visualizar mensagem'}>
                      <span>
                        <IconButton
                          aria-label={`Pré-visualizar mensagem de ${a.nome}`}
                          disabled={!modelo || !elegivel || sem}
                          onClick={() => void abrirPrevia(a)}
                        >
                          <VisibilityOutlinedIcon />
                        </IconButton>
                      </span>
                    </Tooltip>
                  </TableCell>
                </TableRow>
              )
            })}
          </TableBody>
        </Table>
      </TableContainer>
    )
  }

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4" component="h1" gutterBottom sx={{ fontWeight: 700 }}>
          Preparar envio
        </Typography>
        <Typography color="text.secondary">
          Escolha os alunos irregulares e o modelo de mensagem, revise os textos e autorize o envio aos responsáveis.
        </Typography>
      </Box>

      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
        <TextField
          select
          fullWidth
          label="Importação"
          value={idImportacao}
          onChange={(e) => void trocarImportacao(e.target.value)}
          disabled={importacoes.length === 0}
          helperText={
            dados?.importacao
              ? `Período de ${dataBr(dados.importacao.periodoInicio)} a ${dataBr(dados.importacao.periodoFim)}`
              : undefined
          }
        >
          {importacoes.map((i) => (
            <MenuItem key={i.id} value={i.id}>
              {i.nomeArquivo} — {dataHora(i.dataHora)}
            </MenuItem>
          ))}
        </TextField>
        <TextField
          select
          fullWidth
          label="Modelo de mensagem"
          value={idModelo}
          onChange={(e) => setIdModelo(e.target.value)}
          helperText={
            modelos.length === 0
              ? 'Nenhum modelo ativo. Cadastre um modelo para gerar as mensagens.'
              : modelo
                ? `Regra: ${modelo.nomeDaRegra}. Só alunos dessa regra podem ser selecionados.`
                : 'Escolha o modelo para liberar a seleção por regra.'
          }
        >
          {modelos.map((m) => (
            <MenuItem key={m.id} value={m.id}>
              {m.titulo} ({m.nomeDaRegra})
            </MenuItem>
          ))}
        </TextField>
      </Stack>

      {corpo()}

      {alunos.length > 0 && (
        <Paper variant="outlined" sx={{ p: 2 }}>
          <Stack spacing={2}>
            <Typography>
              <strong>{escolhidos.length}</strong> {escolhidos.length === 1 ? 'aluno selecionado' : 'alunos selecionados'}:{' '}
              <strong>{comResponsavel.length}</strong> com responsável cadastrado e <strong>{faltamResponsavel.length}</strong>{' '}
              sem responsável.
            </Typography>
            {faltamResponsavel.length > 0 && (
              <Alert
                severity="warning"
                action={
                  <Button
                    color="inherit"
                    size="small"
                    onClick={() => {
                      setEmSequencia(true)
                      setCadastrando(faltamResponsavel[0])
                    }}
                  >
                    Cadastrar agora
                  </Button>
                }
              >
                {faltamResponsavel.length === 1 ? 'Um aluno' : `${faltamResponsavel.length} alunos`} sem responsável não{' '}
                {faltamResponsavel.length === 1 ? 'entra' : 'entram'} no envio. Cadastre o responsável aqui mesmo; a seleção é
                mantida.
              </Alert>
            )}
            <Box>
              <Button
                variant="contained"
                size="large"
                disabled={!modelo || comResponsavel.length === 0}
                onClick={() =>
                  modelo && setRevisao({ idModelo: modelo.id, titulo: modelo.titulo, ids: comResponsavel.map((a) => a.idDoAluno) })
                }
              >
                Revisar mensagens
              </Button>
              {!modelo && (
                <Typography variant="caption" color="text.secondary" sx={{ ml: 2 }}>
                  Escolha um modelo de mensagem.
                </Typography>
              )}
            </Box>
          </Stack>
        </Paper>
      )}

      {cadastrando && (
        <FormularioResponsavel
          key={cadastrando.idDoAluno}
          titulo={`Responsável de ${cadastrando.nome}`}
          onSalvar={salvarResponsavel}
          onCancelar={() => {
            setCadastrando(null)
            setEmSequencia(false)
          }}
        />
      )}

      {previaIndividual && (
        <Dialog open onClose={() => setPreviaIndividual(null)} maxWidth="sm" fullWidth>
          <DialogTitle>Mensagem para {previaIndividual.aluno.nome}</DialogTitle>
          <DialogContent>
            {previaIndividual.erro ? (
              <Alert severity="error">{previaIndividual.erro}</Alert>
            ) : !previaIndividual.previa ? (
              <Box sx={{ display: 'flex', justifyContent: 'center', p: 2 }}>
                <CircularProgress aria-label="Gerando mensagem" />
              </Box>
            ) : previaIndividual.previa.conteudo === null ? (
              <Alert severity="warning">{previaIndividual.previa.motivo}</Alert>
            ) : (
              <Typography sx={{ whiteSpace: 'pre-wrap' }}>{previaIndividual.previa.conteudo}</Typography>
            )}
          </DialogContent>
          <DialogActions>
            <Button onClick={() => setPreviaIndividual(null)}>Fechar</Button>
          </DialogActions>
        </Dialog>
      )}

      {revisao && (
        <RevisaoDoEnvio
          idModelo={revisao.idModelo}
          tituloDoModelo={revisao.titulo}
          idsDosAlunos={revisao.ids}
          onFechar={() => setRevisao(null)}
          onConcluido={concluido}
        />
      )}
    </Stack>
  )
}

export default PrepararEnvio
