import { useState } from 'react'
import type { FormEvent } from 'react'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import { ErroApi } from '../regras/api.ts'
import { validarResponsavel } from '../alunos/tipos.ts'
import type { DadosResponsavel } from '../alunos/tipos.ts'

type Erros = Partial<Record<keyof DadosResponsavel, string>>

const VAZIO: DadosResponsavel = { nome: '', grauParentesco: '', telefone: '', email: '' }

const CAMPOS: [keyof DadosResponsavel, string][] = [
  ['nome', 'Nome'],
  ['grauParentesco', 'Grau de parentesco'],
  ['telefone', 'Telefone'],
  ['email', 'E-mail (opcional)'],
]

interface Props {
  inicial?: DadosResponsavel
  // Substitui o título padrão ("Novo responsável" / "Editar responsável"), por exemplo para citar o aluno.
  titulo?: string
  onSalvar: (dados: DadosResponsavel) => Promise<void>
  onCancelar: () => void
}

function FormularioResponsavel({ inicial, titulo, onSalvar, onCancelar }: Props) {
  const [dados, setDados] = useState<DadosResponsavel>(inicial ?? VAZIO)
  const [tentouSalvar, setTentouSalvar] = useState(false)
  const [salvando, setSalvando] = useState(false)
  const [errosDoServidor, setErrosDoServidor] = useState<Erros>({})
  const [erroGeral, setErroGeral] = useState<string | null>(null)
  const erros = validarResponsavel(dados)

  function alterar(campo: keyof DadosResponsavel, valor: string) {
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
      const erroApi = erro instanceof ErroApi ? erro : new ErroApi('Não foi possível salvar o responsável.')
      setErrosDoServidor(erroApi.erros as Erros)
      if (Object.keys(erroApi.erros).length === 0) setErroGeral(erroApi.message)
      setSalvando(false)
    }
  }

  const erroVisivel = (campo: keyof DadosResponsavel) => errosDoServidor[campo] ?? (tentouSalvar ? erros[campo] : undefined)

  return (
    <Dialog open onClose={salvando ? undefined : onCancelar} maxWidth="sm" fullWidth>
      <form onSubmit={aoEnviar} noValidate>
        <DialogTitle>{titulo ?? (inicial ? 'Editar responsável' : 'Novo responsável')}</DialogTitle>
        <DialogContent dividers>
          <Stack spacing={2} sx={{ pt: 1 }}>
            {CAMPOS.map(([campo, rotulo]) => (
              <TextField
                key={campo}
                label={rotulo}
                value={dados[campo]}
                onChange={(e) => alterar(campo, e.target.value)}
                error={!!erroVisivel(campo)}
                helperText={erroVisivel(campo)}
                fullWidth
              />
            ))}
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

export default FormularioResponsavel
