import { useState } from 'react'
import type { FormEvent } from 'react'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import { ErroApi } from '../regras/api.ts'
import { NIVEIS, PERIODOS, validarTurma } from '../alunos/tipos.ts'
import type { DadosTurma } from '../alunos/tipos.ts'

type Erros = Partial<Record<keyof DadosTurma, string>>

const VAZIO: DadosTurma = { idTurma: '', ano: '', nivelEscolar: '', tipoEnsino: '', periodo: '' }

interface Props {
  // Com inicial, o formulário edita a turma; o código não pode ser alterado.
  inicial?: DadosTurma
  onSalvar: (dados: DadosTurma) => Promise<void>
  onCancelar: () => void
}

function FormularioTurma({ inicial, onSalvar, onCancelar }: Props) {
  const editando = !!inicial
  const [dados, setDados] = useState<DadosTurma>(inicial ?? VAZIO)
  const [tentouSalvar, setTentouSalvar] = useState(false)
  const [salvando, setSalvando] = useState(false)
  const [errosDoServidor, setErrosDoServidor] = useState<Erros>({})
  const [erroGeral, setErroGeral] = useState<string | null>(null)
  const erros = validarTurma(dados)

  function alterar(campo: keyof DadosTurma, valor: string) {
    setDados((atuais) => ({ ...atuais, [campo]: valor }))
    setErrosDoServidor((atuais) => ({ ...atuais, [campo]: undefined }))
  }

  async function aoEnviar(evento: FormEvent) {
    evento.preventDefault()
    setTentouSalvar(true)
    if (Object.keys(erros).length > 0 || salvando) return

    setSalvando(true)
    setErroGeral(null)
    try {
      await onSalvar(dados)
    } catch (erro) {
      const erroApi = erro instanceof ErroApi ? erro : new ErroApi('Não foi possível salvar a turma.')
      setErrosDoServidor(erroApi.erros as Erros)
      if (Object.keys(erroApi.erros).length === 0) setErroGeral(erroApi.message)
      setSalvando(false)
    }
  }

  const erroVisivel = (campo: keyof DadosTurma) => errosDoServidor[campo] ?? (tentouSalvar ? erros[campo] : undefined)

  return (
    <Dialog open onClose={salvando ? undefined : onCancelar} maxWidth="sm" fullWidth>
      <form onSubmit={aoEnviar} noValidate>
        <DialogTitle>{editando ? 'Editar turma' : 'Nova turma'}</DialogTitle>
        <DialogContent dividers>
          <Stack spacing={2} sx={{ pt: 1 }}>
            <TextField
              label="Código da turma"
              value={dados.idTurma}
              onChange={(e) => alterar('idTurma', e.target.value)}
              error={!!erroVisivel('idTurma')}
              helperText={
                erroVisivel('idTurma') ??
                (editando ? 'O código não pode ser alterado.' : 'O mesmo código usado na planilha, por exemplo 2079040.')
              }
              disabled={editando}
              slotProps={{ htmlInput: { maxLength: 12 } }}
              fullWidth
            />
            <TextField
              select
              label="Nível escolar"
              value={dados.nivelEscolar}
              onChange={(e) => alterar('nivelEscolar', e.target.value)}
              error={!!erroVisivel('nivelEscolar')}
              helperText={erroVisivel('nivelEscolar')}
              fullWidth
            >
              {Object.entries(NIVEIS).map(([valor, rotulo]) => (
                <MenuItem key={valor} value={valor}>
                  {rotulo}
                </MenuItem>
              ))}
            </TextField>
            <TextField
              label="Ano"
              type="number"
              value={dados.ano}
              onChange={(e) => alterar('ano', e.target.value)}
              error={!!erroVisivel('ano')}
              helperText={erroVisivel('ano') ?? 'De 1 a 9 (por exemplo, 2 para o 2º ano).'}
              slotProps={{ htmlInput: { min: 1, max: 9 } }}
              fullWidth
            />
            <TextField
              label="Tipo de ensino (opcional)"
              value={dados.tipoEnsino}
              onChange={(e) => alterar('tipoEnsino', e.target.value)}
              error={!!erroVisivel('tipoEnsino')}
              helperText={erroVisivel('tipoEnsino') ?? 'Por exemplo, REG 1.'}
              slotProps={{ htmlInput: { maxLength: 15 } }}
              fullWidth
            />
            <TextField
              select
              label="Período (opcional)"
              value={dados.periodo}
              onChange={(e) => alterar('periodo', e.target.value)}
              fullWidth
            >
              <MenuItem value="">Não informado</MenuItem>
              {Object.entries(PERIODOS).map(([valor, rotulo]) => (
                <MenuItem key={valor} value={valor}>
                  {rotulo}
                </MenuItem>
              ))}
            </TextField>
            {erroGeral && <Alert severity="error">{erroGeral}</Alert>}
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={onCancelar} disabled={salvando}>
            Cancelar
          </Button>
          <Button type="submit" variant="contained" loading={salvando}>
            Salvar
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  )
}

export default FormularioTurma
