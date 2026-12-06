import { useState } from 'react'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { cancelarMensagem, enviarMensagem } from '../mensagens/api.ts'
import { SITUACOES } from '../mensagens/tipos.ts'
import type { Mensagem } from '../mensagens/tipos.ts'

export const dataHora = (iso: string) => new Date(iso).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' })

function Campo({ rotulo, children }: { rotulo: string; children: React.ReactNode }) {
  return (
    <div>
      <Typography variant="caption" color="text.secondary">
        {rotulo}
      </Typography>
      <Typography component="div">{children}</Typography>
    </div>
  )
}

interface Props {
  mensagem: Mensagem
  onFechar: () => void
  /** Chamado com a mensagem atualizada depois de uma ação (por exemplo, cancelar). */
  onAtualizada: (mensagem: Mensagem) => void
}

function DetalhesDaMensagem({ mensagem, onFechar, onAtualizada }: Props) {
  const [cancelando, setCancelando] = useState(false)
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)
  const situacao = SITUACOES[mensagem.status]
  const d = mensagem.destinatario

  async function enviarAgora() {
    setEnviando(true)
    setErro(null)
    try {
      onAtualizada(await enviarMensagem(mensagem.id))
    } catch (e) {
      setErro((e as Error).message)
    } finally {
      setEnviando(false)
    }
  }

  async function cancelar() {
    if (!window.confirm('Cancelar esta mensagem? Ela não será enviada e a ação não pode ser desfeita.')) return
    setCancelando(true)
    setErro(null)
    try {
      onAtualizada(await cancelarMensagem(mensagem.id))
    } catch (e) {
      setErro((e as Error).message)
    } finally {
      setCancelando(false)
    }
  }

  return (
    <Dialog open onClose={onFechar} fullWidth maxWidth="sm" aria-labelledby="titulo-da-mensagem">
      <DialogTitle id="titulo-da-mensagem">Detalhes da mensagem</DialogTitle>
      <DialogContent>
        <Stack spacing={2} sx={{ pt: 1 }}>
          {erro && <Alert severity="error">{erro}</Alert>}
          <Campo rotulo="Situação">
            <Chip size="small" label={situacao.rotulo} color={situacao.cor} />
          </Campo>
          <Campo rotulo="Aluno">
            {mensagem.nomeDoAluno} ({mensagem.idDoAluno}) · turma {mensagem.idTurma}
          </Campo>
          <Campo rotulo="Destinatário">
            {d ? `${d.nome} (${d.grauParentesco}) · ${d.telefone}` : 'Não registrado'}
          </Campo>
          <Campo rotulo="Cenário de irregularidade">{mensagem.nomeDaRegra}</Campo>
          <Campo rotulo="Conteúdo">
            <Typography component="div" sx={{ whiteSpace: 'pre-wrap', p: 1.5, bgcolor: 'action.hover', borderRadius: 1 }}>
              {mensagem.conteudo}
            </Typography>
          </Campo>
          {mensagem.erroDeEnvio && (
            <Alert severity={mensagem.status === 'FALHA' ? 'error' : 'warning'}>
              {mensagem.erroDeEnvio}
              {mensagem.status === 'PENDENTE' && ' A mensagem continua pendente.'}
            </Alert>
          )}
          <Campo rotulo="Registrada em">{dataHora(mensagem.criadoEm)}</Campo>
          <Campo rotulo="Enviada em">{mensagem.enviadoEm ? dataHora(mensagem.enviadoEm) : 'Ainda não enviada'}</Campo>
          <Campo rotulo="Tentativas de envio">{mensagem.tentativasDeEnvio}</Campo>
        </Stack>
      </DialogContent>
      <DialogActions>
        {mensagem.status === 'PENDENTE' && (
          <>
            <Button color="error" onClick={cancelar} disabled={cancelando || enviando}>
              Cancelar mensagem
            </Button>
            <Button variant="contained" onClick={enviarAgora} disabled={cancelando || enviando}>
              {enviando ? 'Enviando...' : mensagem.tentativasDeEnvio > 0 || mensagem.erroDeEnvio ? 'Tentar de novo' : 'Enviar agora'}
            </Button>
          </>
        )}
        <Button onClick={onFechar}>Fechar</Button>
      </DialogActions>
    </Dialog>
  )
}

export default DetalhesDaMensagem
