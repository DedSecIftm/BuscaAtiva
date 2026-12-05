import { useRef, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { useOutletContext } from 'react-router'
import AreaDeEnvio from '../components/AreaDeEnvio.tsx'
import HistoricoDeImportacoes from '../components/HistoricoDeImportacoes.tsx'
import ListaDeArquivos from '../components/ListaDeArquivos.tsx'
import PreviaDoArquivo from '../components/PreviaDoArquivo.tsx'
import ResultadoDaImportacao, { type ResultadoDoArquivo } from '../components/ResultadoDaImportacao.tsx'
import { ImportacaoCancelada, importarPlanilha, type Periodo } from '../importacao/api.ts'
import { motivoDaRecusa } from '../importacao/lerArquivo.ts'
import { paraIso, periodoPadrao, problemasDoPeriodo } from '../importacao/periodo.ts'
import type { ArquivoCarregado } from '../importacao/tipos.ts'
import type { ArquivosImportados } from '../importacao/useArquivosImportados.ts'

interface Recusado {
  nome: string
  motivo: string
}

type Pronto = Extract<ArquivoCarregado, { status: 'pronto' }>

function ImportarFrequencias() {
  const { itens, adicionarArquivos, remover, limpar } = useOutletContext<ArquivosImportados>()
  const [recusados, setRecusados] = useState<Recusado[]>([])
  // Guarda o id e não o item: assim a prévia acompanha a lista (ex.: o arquivo removido fecha a prévia).
  const [idEmPrevia, setIdEmPrevia] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)
  const [cancelada, setCancelada] = useState(false)
  const [resultados, setResultados] = useState<ResultadoDoArquivo[]>([])
  const controle = useRef<AbortController | null>(null)
  // A planilha não traz datas: o usuário informa a que período a frequência se refere.
  // "Hoje" é fixado quando a tela abre: calcular a cada renderização tornaria o componente imprevisível. Se a tela
  // ficar aberta virando a meia-noite, o backend continua conferindo o período com a data real.
  const [hoje] = useState(() => paraIso(new Date()))
  const [periodo, setPeriodo] = useState<Periodo>(() => periodoPadrao())
  // Muda a cada importação concluída, para o histórico buscar a lista de novo.
  const [versaoDoHistorico, setVersaoDoHistorico] = useState(0)

  function receberArquivos(lista: FileList) {
    const arquivos = Array.from(lista)
    setRecusados(
      arquivos.flatMap((a) => {
        const motivo = motivoDaRecusa(a)
        return motivo ? [{ nome: a.name, motivo }] : []
      }),
    )
    adicionarArquivos(arquivos)
  }

  const prontos = itens.filter((item): item is Pronto => item.status === 'pronto')
  const totalRegistros = prontos.reduce((soma, item) => soma + item.tabela.linhas.length, 0)
  const lendo = itens.some((item) => item.status === 'lendo')
  const emPrevia = itens.find((item) => item.id === idEmPrevia)
  const problemasPeriodo = problemasDoPeriodo(periodo, hoje)
  const periodoValido = !problemasPeriodo.inicio && !problemasPeriodo.fim

  // Um arquivo por vez: uma falha afeta só aquele arquivo, que continua na lista para nova tentativa.
  async function importar(arquivos: Pronto[]) {
    const atual = new AbortController()
    controle.current = atual
    setEnviando(true)
    setCancelada(false)
    setResultados([])
    let algumImportado = false
    for (const item of arquivos) {
      if (atual.signal.aborted) break
      const nome = item.arquivo.name
      try {
        const resultado = await importarPlanilha(item.arquivo, periodo, atual.signal)
        setResultados((atuais) => [...atuais, { nome, resultado }])
        remover(item.id)
        algumImportado = true
      } catch (erro) {
        // O cancelamento pode chegar também enquanto a resposta é lida, e aí o erro não é ImportacaoCancelada.
        if (erro instanceof ImportacaoCancelada || atual.signal.aborted) break
        const falha = erro instanceof Error ? erro.message : 'Não foi possível importar o arquivo.'
        setResultados((atuais) => [...atuais, { nome, falha }])
      }
    }
    controle.current = null
    setEnviando(false)
    if (algumImportado) setVersaoDoHistorico((v) => v + 1)
  }

  function cancelarImportacao() {
    controle.current?.abort()
    setCancelada(true)
  }

  function importarDaPrevia(item: Pronto) {
    setIdEmPrevia(null)
    importar([item])
  }

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4" component="h1" gutterBottom sx={{ fontWeight: 700 }}>
          Importar frequências dos alunos
        </Typography>
        <Typography color="text.secondary">
          Envie a planilha exportada do sistema da escola, com as colunas Turma, ID SIMADE, Estudante, % de
          presença e Faltas. Formato aceito: Excel (.xlsx), até 10 MB. Informe o período da frequência e confira os
          dados em "Ver dados" antes de importar. Ao final, um relatório mostra o que foi importado e o que ficou de
          fora.
        </Typography>
      </Box>

      <AreaDeEnvio onArquivos={receberArquivos} desabilitada={enviando} />

      {recusados.length > 0 && (
        <Alert severity="warning" onClose={() => setRecusados([])}>
          {recusados.length === 1 ? 'Um arquivo não foi aceito:' : `${recusados.length} arquivos não foram aceitos:`}
          <Box component="ul" sx={{ m: 0, mt: 0.5, pl: 2.5 }}>
            {recusados.map(({ nome, motivo }) => (
              <li key={nome} style={{ wordBreak: 'break-all' }}>
                "{nome}": {motivo}.
              </li>
            ))}
          </Box>
        </Alert>
      )}

      <Paper variant="outlined" sx={{ p: 2 }}>
        <Typography variant="h6" component="h2">
          Período da frequência
        </Typography>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
          A planilha não informa datas. Indique de quando a quando são as presenças e faltas dela.
        </Typography>
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
          <TextField
            label="Início"
            type="date"
            value={periodo.inicio}
            onChange={(e) => setPeriodo((atual) => ({ ...atual, inicio: e.target.value }))}
            error={!!problemasPeriodo.inicio}
            helperText={problemasPeriodo.inicio}
            disabled={enviando}
            slotProps={{ inputLabel: { shrink: true }, htmlInput: { max: periodo.fim || hoje } }}
          />
          <TextField
            label="Fim"
            type="date"
            value={periodo.fim}
            onChange={(e) => setPeriodo((atual) => ({ ...atual, fim: e.target.value }))}
            error={!!problemasPeriodo.fim}
            helperText={problemasPeriodo.fim}
            disabled={enviando}
            slotProps={{ inputLabel: { shrink: true }, htmlInput: { min: periodo.inicio, max: hoje } }}
          />
        </Stack>
      </Paper>

      <ListaDeArquivos
        itens={itens}
        onRemover={remover}
        onVerDados={(item) => setIdEmPrevia(item.id)}
        bloqueado={enviando}
      />

      <Stack
        direction={{ xs: 'column', sm: 'row' }}
        spacing={2}
        sx={{ alignItems: { sm: 'center' }, justifyContent: 'space-between' }}
      >
        <Typography color="text.secondary">
          {prontos.length === 0
            ? 'Nenhum arquivo pronto para importar'
            : `${prontos.length} ${prontos.length === 1 ? 'arquivo pronto' : 'arquivos prontos'} · ${totalRegistros} ${totalRegistros === 1 ? 'registro' : 'registros'}`}
        </Typography>
        <Stack direction="row" spacing={2}>
          {enviando ? (
            <Button variant="outlined" color="error" onClick={cancelarImportacao}>
              Cancelar importação
            </Button>
          ) : (
            <Button variant="outlined" disabled={itens.length === 0} onClick={limpar}>
              Limpar tudo
            </Button>
          )}
          <Button
            variant="contained"
            size="large"
            disabled={prontos.length === 0 || lendo || !periodoValido}
            loading={enviando}
            onClick={() => importar(prontos)}
          >
            Importar
          </Button>
        </Stack>
      </Stack>

      {cancelada && !enviando && (
        <Alert severity="info" onClose={() => setCancelada(false)}>
          Importação cancelada. Os arquivos que não chegaram a ser importados continuam na lista. Se o cancelamento
          aconteceu durante o envio de um arquivo, o servidor pode ter concluído a importação dele; confira antes de
          enviá-lo de novo.
        </Alert>
      )}

      {resultados.map((item, indice) => (
        <ResultadoDaImportacao
          key={`${indice}-${item.nome}`}
          item={item}
          onFechar={() => setResultados((atuais) => atuais.filter((r) => r !== item))}
        />
      ))}

      <HistoricoDeImportacoes versao={versaoDoHistorico} />

      {emPrevia && (
        <PreviaDoArquivo
          item={emPrevia}
          onFechar={() => setIdEmPrevia(null)}
          onCancelar={
            enviando
              ? undefined
              : () => {
                  remover(emPrevia.id)
                  setIdEmPrevia(null)
                }
          }
          onImportar={
            emPrevia.status === 'pronto' && !enviando && periodoValido ? () => importarDaPrevia(emPrevia) : undefined
          }
        />
      )}
    </Stack>
  )
}

export default ImportarFrequencias
