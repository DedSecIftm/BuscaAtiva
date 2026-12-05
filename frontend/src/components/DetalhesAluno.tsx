import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import IconButton from '@mui/material/IconButton'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import AddIcon from '@mui/icons-material/Add'
import DeleteOutlinedIcon from '@mui/icons-material/DeleteOutlined'
import EditOutlinedIcon from '@mui/icons-material/EditOutlined'
import FormularioResponsavel from './FormularioResponsavel.tsx'
import { atualizarResponsavel, criarResponsavel, excluirResponsavel, listarResponsaveis } from '../alunos/api.ts'
import type { Aluno, DadosResponsavel, Responsavel } from '../alunos/tipos.ts'

type Edicao = null | 'novo' | Responsavel

interface Props {
  aluno: Aluno
  onFechar: () => void
  onQuantidade: (idDoAluno: string, quantidade: number) => void
}

function DetalhesAluno({ aluno, onFechar, onQuantidade }: Props) {
  const [responsaveis, setResponsaveis] = useState<Responsavel[] | null>(null)
  const [erro, setErro] = useState<string | null>(null)
  const [edicao, setEdicao] = useState<Edicao>(null)

  useEffect(() => {
    listarResponsaveis(aluno.idDoAluno)
      .then(setResponsaveis)
      .catch((e: Error) => setErro(e.message))
  }, [aluno.idDoAluno])

  function atualizar(lista: Responsavel[]) {
    setResponsaveis(lista)
    onQuantidade(aluno.idDoAluno, lista.length)
  }

  async function salvar(dados: DadosResponsavel) {
    const lista = responsaveis ?? []
    if (edicao === 'novo') {
      atualizar([...lista, await criarResponsavel(aluno.idDoAluno, dados)])
    } else if (edicao) {
      const salvo = await atualizarResponsavel(edicao.id, dados)
      atualizar(lista.map((r) => (r.id === salvo.id ? salvo : r)))
    }
    setEdicao(null)
  }

  async function excluir(responsavel: Responsavel) {
    if (!window.confirm(`Excluir o responsável ${responsavel.nome}?`)) return
    try {
      await excluirResponsavel(responsavel.id)
      atualizar((responsaveis ?? []).filter((r) => r.id !== responsavel.id))
    } catch (e) {
      setErro((e as Error).message)
    }
  }

  const { turma } = aluno

  return (
    <Dialog open onClose={onFechar} maxWidth="sm" fullWidth>
      <DialogTitle>{aluno.nome}</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2}>
          <Typography color="text.secondary">
            Matrícula {aluno.idDoAluno} · Turma {turma.idTurma} ({[`${turma.ano}º ano`, turma.tipoEnsino, turma.periodo?.toLowerCase()].filter(Boolean).join(', ')})
          </Typography>
          <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
            <Typography variant="h6" component="h2">
              Responsáveis
            </Typography>
            <Button startIcon={<AddIcon />} onClick={() => setEdicao('novo')} disabled={!responsaveis}>
              Adicionar
            </Button>
          </Stack>
          {erro && <Alert severity="error">{erro}</Alert>}
          {!responsaveis && !erro && <CircularProgress aria-label="Carregando responsáveis" />}
          {responsaveis?.length === 0 && <Typography color="text.secondary">Nenhum responsável cadastrado.</Typography>}
          {responsaveis?.map((r) => (
            <Stack key={r.id} direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
              <div>
                <Typography>
                  {r.nome} ({r.grauParentesco})
                </Typography>
                <Typography variant="body2" color="text.secondary">
                  {[r.telefone, r.email].filter(Boolean).join(' · ')}
                </Typography>
              </div>
              <div>
                <IconButton aria-label={`Editar ${r.nome}`} onClick={() => setEdicao(r)}>
                  <EditOutlinedIcon />
                </IconButton>
                <IconButton aria-label={`Excluir ${r.nome}`} onClick={() => excluir(r)}>
                  <DeleteOutlinedIcon />
                </IconButton>
              </div>
            </Stack>
          ))}
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onFechar}>Fechar</Button>
      </DialogActions>
      {edicao && (
        <FormularioResponsavel
          inicial={edicao === 'novo' ? undefined : { ...edicao, email: edicao.email ?? '' }}
          onSalvar={salvar}
          onCancelar={() => setEdicao(null)}
        />
      )}
    </Dialog>
  )
}

export default DetalhesAluno
