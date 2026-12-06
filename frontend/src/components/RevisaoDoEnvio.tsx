import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { confirmarEnvio, gerarPrevias } from '../envio/api.ts'
import AndamentoDoEnvio from './AndamentoDoEnvio.tsx'
import { LIMITE_DA_MENSAGEM } from '../envio/tipos.ts'
import type { ConfirmacaoDeEnvio, Previa } from '../envio/tipos.ts'

interface Props {
  idModelo: string
  tituloDoModelo: string
  // Alunos selecionados, na ordem da lista. Os sem responsável ficam de fora do envio.
  idsDosAlunos: string[]
  onFechar: () => void
  // Chamado quando o usuário conclui, depois de o envio ter sido autorizado.
  onConcluido: () => void
}

function mensagemDe(erro: unknown): string {
  return erro instanceof Error ? erro.message : 'Ocorreu um erro inesperado.'
}

function RevisaoDoEnvio({ idModelo, tituloDoModelo, idsDosAlunos, onFechar, onConcluido }: Props) {
  const [previas, setPrevias] = useState<Previa[] | null>(null)
  const [erro, setErro] = useState<string | null>(null)
  // Texto de cada aluno, que o usuário pode alterar; o original fica nas prévias.
  const [textos, setTextos] = useState<Record<string, string>>({})
  const [confirmando, setConfirmando] = useState(false)
  const [enviando, setEnviando] = useState(false)
  const [resultado, setResultado] = useState<ConfirmacaoDeEnvio | null>(null)

  useEffect(() => {
    let ativo = true
    gerarPrevias(idModelo, idsDosAlunos)
      .then((lista) => {
        if (!ativo) return
        setPrevias(lista)
        setTextos(
          Object.fromEntries(
            lista.filter((p) => p.conteudo !== null).map((p): [string, string] => [p.idDoAluno, p.conteudo ?? '']),
          ),
        )
      })
      .catch((e: unknown) => ativo && setErro(mensagemDe(e)))
    return () => {
      ativo = false
    }
  }, [idModelo, idsDosAlunos])

  const prontas = (previas ?? []).filter((p) => p.conteudo !== null)
  const excluidas = (previas ?? []).filter((p) => p.conteudo === null)
  const invalida = (p: Previa) => !(textos[p.idDoAluno] ?? '').trim() || (textos[p.idDoAluno] ?? '').length > LIMITE_DA_MENSAGEM
  const temInvalida = prontas.some(invalida)

  async function enviar() {
    setEnviando(true)
    setErro(null)
    try {
      const itens = prontas.map((p) => ({ idDoAluno: p.idDoAluno, conteudo: textos[p.idDoAluno].trim() }))
      setResultado(await confirmarEnvio(idModelo, itens))
      setConfirmando(false)
    } catch (e) {
      setErro(mensagemDe(e))
      setConfirmando(false)
    } finally {
      setEnviando(false)
    }
  }

  if (resultado) {
    return (
      <Dialog open maxWidth="sm" fullWidth>
        <DialogTitle>Envio autorizado</DialogTitle>
        <DialogContent>
          <Stack spacing={2}>
            <Alert severity="success">
              {resultado.criadas} {resultado.criadas === 1 ? 'mensagem registrada' : 'mensagens registradas'} para envio pelo
              WhatsApp aos responsáveis.
            </Alert>
            {resultado.idsDasMensagens.length > 0 && <AndamentoDoEnvio ids={resultado.idsDasMensagens} />}
            {resultado.ignorados.length > 0 && (
              <Alert severity="warning">
                {resultado.ignorados.length} {resultado.ignorados.length === 1 ? 'aluno ficou' : 'alunos ficaram'} de fora:{' '}
                {resultado.ignorados.map((i) => `${i.idDoAluno} (${i.motivo})`).join('; ')}
              </Alert>
            )}
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button variant="contained" onClick={onConcluido}>
            Concluir
          </Button>
        </DialogActions>
      </Dialog>
    )
  }

  return (
    <>
      <Dialog open onClose={enviando ? undefined : onFechar} maxWidth="md" fullWidth scroll="paper">
        <DialogTitle>Revisar mensagens</DialogTitle>
        <DialogContent dividers>
          {!previas && !erro && (
            <Box sx={{ display: 'flex', justifyContent: 'center', p: 4 }}>
              <CircularProgress aria-label="Gerando mensagens" />
            </Box>
          )}
          {erro && (
            <Alert severity="error" sx={{ mb: 2 }}>
              {erro}
            </Alert>
          )}
          {previas && (
            <Stack spacing={2}>
              <Typography color="text.secondary">
                Modelo: <strong>{tituloDoModelo}</strong>. Cada texto pode ser ajustado antes do envio; a alteração vale só
                para esse aluno.
              </Typography>
              {excluidas.length > 0 && (
                <Alert severity="warning">
                  {excluidas.length} {excluidas.length === 1 ? 'aluno não entra' : 'alunos não entram'} no envio:{' '}
                  {excluidas.map((p) => `${p.nome} (${p.motivo})`).join('; ')}
                </Alert>
              )}
              {prontas.map((p) => {
                const texto = textos[p.idDoAluno] ?? ''
                return (
                  <Paper key={p.idDoAluno} variant="outlined" sx={{ p: 2 }}>
                    <Stack spacing={1}>
                      <Typography sx={{ fontWeight: 600 }}>{p.nome}</Typography>
                      <TextField
                        multiline
                        minRows={3}
                        fullWidth
                        value={texto}
                        onChange={(e) => setTextos((atuais) => ({ ...atuais, [p.idDoAluno]: e.target.value }))}
                        error={invalida(p)}
                        helperText={
                          !texto.trim()
                            ? 'A mensagem não pode ficar vazia.'
                            : `${texto.length}/${LIMITE_DA_MENSAGEM} caracteres`
                        }
                        slotProps={{ htmlInput: { 'aria-label': `Mensagem para ${p.nome}` } }}
                      />
                      {texto !== p.conteudo && (
                        <Box>
                          <Button size="small" onClick={() => setTextos((atuais) => ({ ...atuais, [p.idDoAluno]: p.conteudo ?? '' }))}>
                            Restaurar texto do modelo
                          </Button>
                        </Box>
                      )}
                    </Stack>
                  </Paper>
                )
              })}
              {prontas.length === 0 && <Alert severity="error">Nenhuma mensagem pode ser enviada com essa seleção.</Alert>}
            </Stack>
          )}
        </DialogContent>
        <DialogActions>
          <Button onClick={onFechar}>Voltar</Button>
          <Button variant="contained" disabled={!previas || prontas.length === 0 || temInvalida} onClick={() => setConfirmando(true)}>
            {`Enviar ${prontas.length} ${prontas.length === 1 ? 'mensagem' : 'mensagens'}`}
          </Button>
        </DialogActions>
      </Dialog>

      <Dialog open={confirmando} onClose={enviando ? undefined : () => setConfirmando(false)}>
        <DialogTitle>Confirmar envio?</DialogTitle>
        <DialogContent>
          <Typography>
            {prontas.length} {prontas.length === 1 ? 'mensagem será enviada' : 'mensagens serão enviadas'} pelo WhatsApp aos
            responsáveis dos alunos selecionados.
            {excluidas.length > 0 &&
              ` ${excluidas.length} ${excluidas.length === 1 ? 'aluno fica' : 'alunos ficam'} de fora, por não ter responsável cadastrado.`}{' '}
            Depois de autorizado, o envio não pode ser desfeito por aqui.
          </Typography>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setConfirmando(false)} disabled={enviando}>
            Cancelar
          </Button>
          <Button variant="contained" onClick={enviar} loading={enviando}>
            Confirmar e enviar
          </Button>
        </DialogActions>
      </Dialog>
    </>
  )
}

export default RevisaoDoEnvio
