import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Chip from '@mui/material/Chip'
import WhatsAppIcon from '@mui/icons-material/WhatsApp'
import { consultarStatusDaComunicacao } from '../comunicacao/api.ts'
import type { StatusDaComunicacao } from '../comunicacao/api.ts'

const INTERVALO_MS = 30000

// Consulta a conexão do WhatsApp de tempos em tempos. Retorna null enquanto não souber, ou se a consulta falhar.
export function useStatusDoWhatsapp(): StatusDaComunicacao | null {
  const [status, setStatus] = useState<StatusDaComunicacao | null>(null)

  useEffect(() => {
    let ativo = true
    const consultar = () =>
      consultarStatusDaComunicacao()
        .then((s) => ativo && setStatus(s))
        .catch(() => ativo && setStatus(null))
    void consultar()
    const t = setInterval(() => void consultar(), INTERVALO_MS)
    return () => {
      ativo = false
      clearInterval(t)
    }
  }, [])

  return status
}

// Indicador pequeno para a barra do topo: verde quando conectado, vermelho quando não.
export function IndicadorDoWhatsapp({ status }: { status: StatusDaComunicacao | null }) {
  if (!status) return null
  const conectado = status.situacao === 'CONECTADO'
  const rotulo = status.provedor === 'simulado' ? 'WhatsApp (teste)' : conectado ? 'WhatsApp conectado' : 'WhatsApp desconectado'
  return (
    <Chip
      size="small"
      icon={<WhatsAppIcon />}
      label={rotulo}
      color={conectado ? 'success' : 'error'}
      sx={{ color: 'common.white', ml: 'auto' }}
      aria-label={rotulo}
    />
  )
}

// Faixa de aviso abaixo da barra: só aparece quando as mensagens não vão sair (ou saem só em teste).
export function FaixaDoWhatsapp({ status }: { status: StatusDaComunicacao | null }) {
  if (!status) return null
  if (status.provedor === 'simulado') {
    return (
      <Alert severity="info" square>
        Modo de teste: as mensagens são apenas registradas, nada é enviado ao WhatsApp.
      </Alert>
    )
  }
  if (status.situacao === 'CONECTADO') return null
  const semProvedor = status.provedor === 'nenhum'
  return (
    <Alert severity={semProvedor ? 'warning' : 'error'} square>
      {semProvedor
        ? 'Nenhum provedor de WhatsApp configurado: as mensagens ficam pendentes e não são enviadas.'
        : `WhatsApp ${status.situacao === 'DESCONECTADO' ? 'desconectado' : 'indisponível'}: as mensagens não serão enviadas.`}{' '}
      {!semProvedor && status.detalhe}
    </Alert>
  )
}
