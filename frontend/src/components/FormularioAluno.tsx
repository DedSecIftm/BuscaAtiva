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
import { TAMANHO_MAX_MATRICULA, TAMANHO_MAX_NOME, validarAluno } from '../alunos/tipos.ts'
import type { DadosAluno, Turma } from '../alunos/tipos.ts'

type Erros = Partial<Record<keyof DadosAluno, string>>

interface Props {
  /** Sem aluno inicial, o formulário cadastra; com ele, edita (e a matrícula fica travada). */
  inicial?: DadosAluno
  turmas: Turma[]
  onSalvar: (dados: DadosAluno) => Promise<void>
  onCancelar: () => void
}

function FormularioAluno({ inicial, turmas, onSalvar, onCancelar }: Props) {
  const [dados, setDados] = useState<DadosAluno>(inicial ?? { idDoAluno: '', nome: '', idTurma: '' })
  const [tentouSalvar, setTentouSalvar] = useState(false)
  const [salvando, setSalvando] = useState(false)
  const [errosDoServidor, setErrosDoServidor] = useState<Erros>({})
  const [erroGeral, setErroGeral] = useState<string | null>(null)
  const erros = validarAluno(dados)

  function alterar(campo: keyof DadosAluno, valor: string) {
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
      const erroApi = erro instanceof ErroApi ? erro : new ErroApi('Não foi possível salvar o aluno.')
      setErrosDoServidor(erroApi.erros as Erros)
      if (Object.keys(erroApi.erros).length === 0) setErroGeral(erroApi.message)
      setSalvando(false)
    }
  }

  const erroVisivel = (campo: keyof DadosAluno) => errosDoServidor[campo] ?? (tentouSalvar ? erros[campo] : undefined)

  return (
    <Dialog open onClose={salvando ? undefined : onCancelar} maxWidth="sm" fullWidth>
      <form onSubmit={aoEnviar} noValidate>
        <DialogTitle>{inicial ? 'Editar aluno' : 'Novo aluno'}</DialogTitle>
        <DialogContent dividers>
          <Stack spacing={2} sx={{ pt: 1 }}>
            <TextField
              label="Matrícula (ID SIMADE)"
              value={dados.idDoAluno}
              onChange={(e) => alterar('idDoAluno', e.target.value)}
              disabled={!!inicial}
              error={!!erroVisivel('idDoAluno')}
              helperText={erroVisivel('idDoAluno') ?? (inicial ? 'A matrícula não pode ser alterada.' : undefined)}
              slotProps={{ htmlInput: { maxLength: TAMANHO_MAX_MATRICULA } }}
              fullWidth
            />
            <TextField
              label="Nome"
              value={dados.nome}
              onChange={(e) => alterar('nome', e.target.value)}
              error={!!erroVisivel('nome')}
              helperText={erroVisivel('nome')}
              slotProps={{ htmlInput: { maxLength: TAMANHO_MAX_NOME } }}
              fullWidth
            />
            <TextField
              select
              label="Turma"
              value={dados.idTurma}
              onChange={(e) => alterar('idTurma', e.target.value)}
              error={!!erroVisivel('idTurma')}
              helperText={
                erroVisivel('idTurma') ??
                (turmas.length === 0 ? 'Nenhuma turma cadastrada. Importe uma planilha primeiro.' : undefined)
              }
              disabled={turmas.length === 0}
              fullWidth
            >
              {turmas.map((t) => (
                <MenuItem key={t.idTurma} value={t.idTurma}>
                  {t.idTurma} ({t.ano}º ano, {t.tipoEnsino})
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

export default FormularioAluno
