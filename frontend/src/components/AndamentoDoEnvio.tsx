import { useCallback, useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import LinearProgress from '@mui/material/LinearProgress'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { consultarAndamento, reenviarMensagem } from '../envio/api.ts'
import type { AndamentoDoEnvio as Andamento } from '../envio/tipos.ts'

const INTERVALO_MS = 3000

interface Props {
  // Mensagens que o usuário acabou de autorizar.
  ids: string[]
}

function mensagemDe(erro: unknown): string {
  return erro instanceof Error ? erro.message : 'Ocorreu um erro inesperado.'
}

// Acompanha o envio das mensagens: barra de progresso, contagem por situação e, para as que deram problema, o motivo
// e um botão para tentar de novo. Atualiza sozinho enquanto houver mensagem na fila.
function AndamentoDoEnvio({ ids }: Props) {
  const [andamento, setAndamento] = useState<Andamento | null>(null)
  const [erro, setErro] = useState<string | null>(null)
  const [reenviando, setReenviando] = useState(false)

  const atualizar = useCallback(async () => {
    try {
      setAndamento(await consultarAndamento(ids))
      setErro(null)
    } catch (e) {
      setErro(mensagemDe(e))
    }
  }, [ids])

  useEffect(() => {
    void atualizar()
  }, [atualizar])

  const concluido = andamento?.concluido ?? false
  const paradas = andamento?.comProblema.some((m) => m.status === 'PENDENTE') ?? false

  // Enquanto houver pendentes sem erro, o servidor ainda está enviando: consulta de novo em instantes.
  useEffect(() => {
    if (concluido || paradas) return
    const t = setInterval(() => void atualizar(), INTERVALO_MS)
    return () => clearInterval(t)
  }, [concluido, paradas, atualizar])

  // Tenta enviar de novo, uma a uma, as mensagens que ficaram na fila (por exemplo, depois de reconectar o WhatsApp).
  async function tentarDeNovo() {
    if (!andamento) return
    setReenviando(true)
    try {
      for (const id of andamento.idsPendentes) {
        await reenviarMensagem(id)
      }
    } catch (e) {
      setErro(mensagemDe(e))
    } finally {
      setReenviando(false)
      void atualizar()
    }
  }

  if (!andamento) {
    return erro ? <Alert severity="error">{erro}</Alert> : <LinearProgress aria-label="Carregando o andamento do envio" />
  }

  const feitas = andamento.total - andamento.pendentes
  const percentual = andamento.total === 0 ? 100 : Math.round((feitas / andamento.total) * 100)
  const sucesso = andamento.enviadas + andamento.entregues

  return (
    <Stack spacing={2}>
      <Box>
        <Stack direction="row" sx={{ mb: 0.5, justifyContent: 'space-between' }}>
          <Typography variant="body2" sx={{ fontWeight: 600 }}>
            {concluido
              ? andamento.falhas === 0
                ? 'Envio concluído'
                : 'Envio concluído, com falhas'
              : paradas
                ? 'Envio parado'
                : 'Enviando...'}
          </Typography>
          <Typography variant="body2" color="text.secondary">
            {feitas} de {andamento.total}
          </Typography>
        </Stack>
        <LinearProgress
          variant="determinate"
          value={percentual}
          color={andamento.falhas > 0 ? 'warning' : 'success'}
          aria-label="Progresso do envio"
        />
      </Box>

      <Stack direction="row" spacing={1} useFlexGap sx={{ flexWrap: 'wrap' }}>
        <Chip color="success" variant={sucesso > 0 ? 'filled' : 'outlined'} label={`${sucesso} enviadas`} />
        <Chip color="default" variant={andamento.pendentes > 0 ? 'filled' : 'outlined'} label={`${andamento.pendentes} na fila`} />
        <Chip color="error" variant={andamento.falhas > 0 ? 'filled' : 'outlined'} label={`${andamento.falhas} com falha`} />
      </Stack>

      {erro && <Alert severity="error">{erro}</Alert>}

      {andamento.comProblema.map((m) => (
        <Alert key={m.id} severity={m.status === 'FALHA' ? 'error' : 'warning'}>
          <strong>{m.nomeDoAluno}</strong>: {m.erro ?? 'Não foi possível enviar.'}
          {m.status === 'PENDENTE' && ' A mensagem continua na fila.'}
        </Alert>
      ))}

      {paradas && (
        <Box>
          <Button variant="outlined" disabled={reenviando} onClick={() => void tentarDeNovo()}>
            {reenviando ? 'Enviando...' : `Tentar enviar de novo (${andamento.idsPendentes.length})`}
          </Button>
        </Box>
      )}
    </Stack>
  )
}

export default AndamentoDoEnvio
