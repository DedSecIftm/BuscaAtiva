import { useRef, useState } from 'react'
import type { FormEvent } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Tooltip from '@mui/material/Tooltip'
import Typography from '@mui/material/Typography'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import { ErroApi } from '../regras/api.ts'
import type { Regra } from '../regras/tipos.ts'
import { CONTEUDO_MAX, TITULO_MAX, preencherComExemplo, validarModelo } from '../modelos/tipos.ts'
import type { DadosModelo, ErrosDoModelo, Variavel } from '../modelos/tipos.ts'

interface Props {
  inicial?: DadosModelo
  regras: Regra[]
  variaveis: Variavel[]
  onSalvar: (dados: DadosModelo) => Promise<void>
  onCancelar: () => void
}

function FormularioModelo({ inicial, regras, variaveis, onSalvar, onCancelar }: Props) {
  const telaPequena = useMediaQuery(useTheme().breakpoints.down('sm'))
  const [dados, setDados] = useState<DadosModelo>(inicial ?? { titulo: '', conteudo: '', idRegra: '' })
  const [tentouSalvar, setTentouSalvar] = useState(false)
  const [salvando, setSalvando] = useState(false)
  const [errosDoServidor, setErrosDoServidor] = useState<ErrosDoModelo>({})
  const [erroGeral, setErroGeral] = useState<string | null>(null)
  const campoDoTexto = useRef<HTMLTextAreaElement | null>(null)

  const erros = validarModelo(dados, variaveis)
  const valido = Object.keys(erros).length === 0
  const regra = regras.find((r) => r.id === dados.idRegra)

  function alterar<Campo extends keyof DadosModelo>(campo: Campo, valor: DadosModelo[Campo]) {
    setDados((atuais) => ({ ...atuais, [campo]: valor }))
    setErrosDoServidor((atuais) => ({ ...atuais, [campo]: undefined }))
  }

  // Coloca a variável onde está o cursor (ou no lugar do trecho selecionado) e devolve o foco ao texto.
  function inserir(variavel: Variavel) {
    const campo = campoDoTexto.current
    const inicio = campo?.selectionStart ?? dados.conteudo.length
    const fim = campo?.selectionEnd ?? dados.conteudo.length
    const novo = dados.conteudo.slice(0, inicio) + variavel.uso + dados.conteudo.slice(fim)
    alterar('conteudo', novo)
    const cursor = inicio + variavel.uso.length
    requestAnimationFrame(() => {
      campo?.focus()
      campo?.setSelectionRange(cursor, cursor)
    })
  }

  async function aoEnviar(evento: FormEvent) {
    evento.preventDefault()
    setTentouSalvar(true)
    if (!valido || salvando) return

    setSalvando(true)
    setErroGeral(null)
    try {
      await onSalvar(dados)
    } catch (erro) {
      const erroApi = erro instanceof ErroApi ? erro : new ErroApi('Não foi possível salvar o modelo.')
      setErrosDoServidor(erroApi.erros as ErrosDoModelo)
      if (Object.keys(erroApi.erros).length === 0) setErroGeral(erroApi.message)
      setSalvando(false)
    }
  }

  const erroVisivel = (campo: keyof DadosModelo) => errosDoServidor[campo] ?? (tentouSalvar ? erros[campo] : undefined)
  // Variável desconhecida é avisada já na digitação, sem esperar o envio.
  const erroDoConteudo = errosDoServidor.conteudo ?? (dados.conteudo.trim() ? erros.conteudo : undefined) ?? erroVisivel('conteudo')

  return (
    <Dialog open onClose={salvando ? undefined : onCancelar} maxWidth="md" fullWidth fullScreen={telaPequena}>
      <form onSubmit={aoEnviar} noValidate>
        <DialogTitle>{inicial ? 'Editar modelo de mensagem' : 'Novo modelo de mensagem'}</DialogTitle>
        <DialogContent dividers>
          <Stack spacing={3}>
            <TextField
              label="Título do modelo"
              placeholder="Ex.: Aviso de faltas seguidas"
              value={dados.titulo}
              onChange={(e) => alterar('titulo', e.target.value)}
              error={!!erroVisivel('titulo')}
              helperText={erroVisivel('titulo') ?? `${dados.titulo.length}/${TITULO_MAX}`}
              autoFocus
              fullWidth
            />

            <TextField
              select
              label="Regra de irregularidade"
              value={dados.idRegra}
              onChange={(e) => alterar('idRegra', e.target.value)}
              error={!!erroVisivel('idRegra')}
              helperText={
                erroVisivel('idRegra') ??
                (regras.length === 0
                  ? 'Nenhuma regra cadastrada. Crie uma regra antes de criar o modelo.'
                  : 'O modelo só pode ser enviado a alunos que se enquadram nessa regra.')
              }
              disabled={regras.length === 0}
              fullWidth
            >
              {regras.map((r) => (
                <MenuItem key={r.id} value={r.id}>
                  {r.nome}
                  {!r.ativa && ' (desativada)'}
                </MenuItem>
              ))}
            </TextField>

            <Box>
              <Typography variant="subtitle2" gutterBottom>
                Variáveis (clique para inserir no texto)
              </Typography>
              <Stack direction="row" sx={{ flexWrap: 'wrap', gap: 0.75 }}>
                {variaveis.map((v) => (
                  <Tooltip key={v.nome} title={v.descricao}>
                    <Chip size="small" variant="outlined" label={v.uso} onClick={() => inserir(v)} />
                  </Tooltip>
                ))}
              </Stack>
            </Box>

            <TextField
              label="Texto da mensagem"
              placeholder="Ex.: Olá, {{nomeResponsavel}}! {{primeiroNomeAluno}} teve {{faltas}} faltas no período."
              value={dados.conteudo}
              onChange={(e) => alterar('conteudo', e.target.value)}
              error={!!erroDoConteudo}
              helperText={erroDoConteudo ?? `${dados.conteudo.length}/${CONTEUDO_MAX}`}
              inputRef={campoDoTexto}
              multiline
              minRows={5}
              fullWidth
            />

            {erroGeral && <Alert severity="error">{erroGeral}</Alert>}

            {dados.conteudo.trim() && (
              <Alert severity="info" icon={false}>
                <strong>Exemplo de como a mensagem vai ficar:</strong>
                <Typography sx={{ whiteSpace: 'pre-wrap', mt: 0.5 }}>{preencherComExemplo(dados.conteudo.trim(), regra)}</Typography>
              </Alert>
            )}
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={onCancelar} disabled={salvando}>
            Cancelar
          </Button>
          <Button type="submit" variant="contained" loading={salvando}>
            Salvar modelo
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  )
}

export default FormularioModelo
