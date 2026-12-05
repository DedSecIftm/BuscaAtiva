import { useCallback, useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import CircularProgress from '@mui/material/CircularProgress'
import FormControlLabel from '@mui/material/FormControlLabel'
import IconButton from '@mui/material/IconButton'
import Paper from '@mui/material/Paper'
import Snackbar from '@mui/material/Snackbar'
import Stack from '@mui/material/Stack'
import Switch from '@mui/material/Switch'
import Tooltip from '@mui/material/Tooltip'
import Typography from '@mui/material/Typography'
import AddIcon from '@mui/icons-material/Add'
import EditOutlinedIcon from '@mui/icons-material/EditOutlined'
import FormularioModelo from '../components/FormularioModelo.tsx'
import { atualizarModelo, criarModelo, definirModeloAtivo, listarModelos, listarVariaveis } from '../modelos/api.ts'
import type { DadosModelo, ModeloDeMensagem, Variavel } from '../modelos/tipos.ts'
import { listarRegras } from '../regras/api.ts'
import type { Regra } from '../regras/tipos.ts'

type Edicao = null | 'novo' | ModeloDeMensagem

function mensagemDe(erro: unknown): string {
  return erro instanceof Error ? erro.message : 'Ocorreu um erro inesperado.'
}

function ModelosDeMensagem() {
  const [modelos, setModelos] = useState<ModeloDeMensagem[]>([])
  const [regras, setRegras] = useState<Regra[]>([])
  const [variaveis, setVariaveis] = useState<Variavel[]>([])
  const [carregando, setCarregando] = useState(true)
  const [erroAoCarregar, setErroAoCarregar] = useState<string | null>(null)
  const [edicao, setEdicao] = useState<Edicao>(null)
  const [alternando, setAlternando] = useState<Set<string>>(new Set())
  const [aviso, setAviso] = useState<string | null>(null)

  const buscar = useCallback(() => {
    Promise.all([listarModelos(), listarRegras(), listarVariaveis()])
      .then(([m, r, v]) => {
        setModelos(m)
        setRegras(r)
        setVariaveis(v)
        setErroAoCarregar(null)
      })
      .catch((erro: unknown) => setErroAoCarregar(mensagemDe(erro)))
      .finally(() => setCarregando(false))
  }, [])

  useEffect(buscar, [buscar])

  function tentarNovamente() {
    setCarregando(true)
    setErroAoCarregar(null)
    buscar()
  }

  function substituir(modelo: ModeloDeMensagem) {
    setModelos((atuais) => atuais.map((m) => (m.id === modelo.id ? modelo : m)))
  }

  // Erros são tratados pelo formulário, que continua aberto para correção.
  async function salvar(dados: DadosModelo) {
    if (edicao === 'novo') {
      const criado = await criarModelo(dados)
      setModelos((atuais) => [criado, ...atuais])
      setAviso('Modelo criado.')
    } else if (edicao) {
      substituir(await atualizarModelo(edicao.id, dados))
      setAviso('Modelo atualizado.')
    }
    setEdicao(null)
  }

  async function alternarAtivo(modelo: ModeloDeMensagem) {
    setAlternando((atuais) => new Set(atuais).add(modelo.id))
    try {
      substituir(await definirModeloAtivo(modelo.id, !modelo.ativo))
    } catch (erro) {
      setAviso(`Não foi possível alterar o modelo. ${mensagemDe(erro)}`)
    } finally {
      setAlternando((atuais) => {
        const restantes = new Set(atuais)
        restantes.delete(modelo.id)
        return restantes
      })
    }
  }

  function conteudo() {
    if (carregando) {
      return (
        <Box sx={{ display: 'flex', justifyContent: 'center', p: 4 }}>
          <CircularProgress aria-label="Carregando modelos" />
        </Box>
      )
    }
    if (erroAoCarregar) {
      return (
        <Alert severity="error" action={<Button color="inherit" onClick={tentarNovamente}>Tentar novamente</Button>}>
          {erroAoCarregar}
        </Alert>
      )
    }
    if (modelos.length === 0) {
      return (
        <Paper variant="outlined" sx={{ p: 4, textAlign: 'center' }}>
          <Typography color="text.secondary">
            Nenhum modelo cadastrado. Clique em "Novo modelo" para criar o primeiro.
          </Typography>
        </Paper>
      )
    }
    return modelos.map((modelo) => (
      <Paper key={modelo.id} variant="outlined" sx={{ p: 2, opacity: modelo.ativo ? 1 : 0.6 }}>
        <Stack
          direction={{ xs: 'column', sm: 'row' }}
          spacing={1}
          sx={{ alignItems: { sm: 'center' }, justifyContent: 'space-between' }}
        >
          <Stack direction="row" spacing={1} sx={{ alignItems: 'center', flexWrap: 'wrap', rowGap: 0.5 }}>
            <Typography variant="h6" component="h2">
              {modelo.titulo}
            </Typography>
            <Chip size="small" variant="outlined" color="primary" label={modelo.nomeDaRegra} />
          </Stack>
          <Stack direction="row" spacing={1} sx={{ alignItems: 'center', flexShrink: 0 }}>
            <FormControlLabel
              control={<Switch checked={modelo.ativo} disabled={alternando.has(modelo.id)} onChange={() => alternarAtivo(modelo)} />}
              label={modelo.ativo ? 'Ativo' : 'Desativado'}
              // Largura fixa para o switch não mudar de lugar quando o texto troca.
              slotProps={{ typography: { sx: { width: '6rem' } } }}
            />
            <Tooltip title="Editar">
              <IconButton aria-label={`Editar ${modelo.titulo}`} onClick={() => setEdicao(modelo)}>
                <EditOutlinedIcon />
              </IconButton>
            </Tooltip>
          </Stack>
        </Stack>
        <Typography
          color="text.secondary"
          sx={{ mt: 1, pt: 1, borderTop: 1, borderColor: 'divider', whiteSpace: 'pre-wrap' }}
        >
          {modelo.conteudo}
        </Typography>
      </Paper>
    ))
  }

  return (
    <Stack spacing={3}>
      <Stack
        direction={{ xs: 'column', sm: 'row' }}
        spacing={2}
        sx={{ justifyContent: 'space-between', alignItems: { sm: 'flex-end' } }}
      >
        <Box>
          <Typography variant="h4" component="h1" gutterBottom sx={{ fontWeight: 700 }}>
            Modelos de mensagem
          </Typography>
          <Typography color="text.secondary">
            Crie o texto que será enviado aos responsáveis. As variáveis, como {'{{nomeAluno}}'}, são preenchidas
            automaticamente com os dados de cada aluno.
          </Typography>
        </Box>
        <Button
          variant="contained"
          size="large"
          startIcon={<AddIcon />}
          onClick={() => setEdicao('novo')}
          disabled={carregando || !!erroAoCarregar}
          sx={{ flexShrink: 0 }}
        >
          Novo modelo
        </Button>
      </Stack>

      {conteudo()}

      {edicao && (
        <FormularioModelo
          inicial={
            edicao === 'novo' ? undefined : { titulo: edicao.titulo, conteudo: edicao.conteudo, idRegra: edicao.idRegra }
          }
          regras={regras}
          variaveis={variaveis}
          onSalvar={salvar}
          onCancelar={() => setEdicao(null)}
        />
      )}

      <Snackbar open={!!aviso} autoHideDuration={4000} onClose={() => setAviso(null)} message={aviso} />
    </Stack>
  )
}

export default ModelosDeMensagem
