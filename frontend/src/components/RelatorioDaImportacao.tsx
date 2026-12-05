import { useState } from 'react'
import type { ReactNode } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Paper from '@mui/material/Paper'
import Tab from '@mui/material/Tab'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableContainer from '@mui/material/TableContainer'
import TableHead from '@mui/material/TableHead'
import TablePagination from '@mui/material/TablePagination'
import TableRow from '@mui/material/TableRow'
import Tabs from '@mui/material/Tabs'
import Typography from '@mui/material/Typography'
import type { AlunoDoRelatorio, ErroDeLinha, ResultadoDaImportacao } from '../importacao/api.ts'
import { formatarPeriodo } from '../importacao/periodo.ts'

// Um número do resumo. "destaque" pinta o valor quando ele pede atenção (erros, alunos sem responsável).
function Indicador({ rotulo, valor, destaque }: { rotulo: string; valor: number; destaque?: 'error' | 'warning' }) {
  return (
    <Paper variant="outlined" sx={{ p: 1.5, minWidth: 0 }}>
      <Typography variant="caption" color="text.secondary" sx={{ display: 'block', lineHeight: 1.3 }}>
        {rotulo}
      </Typography>
      <Typography
        variant="h5"
        component="p"
        sx={{ fontWeight: 700, color: destaque && valor > 0 ? `${destaque}.main` : 'text.primary' }}
      >
        {valor.toLocaleString('pt-BR')}
      </Typography>
    </Paper>
  )
}

interface Coluna<T> {
  titulo: string
  valor: (item: T) => ReactNode
}

// Os relatórios podem ter milhares de linhas: a tabela mostra uma página por vez.
function TabelaPaginada<T>({ itens, colunas, vazio }: { itens: T[]; colunas: Coluna<T>[]; vazio: string }) {
  const [pagina, setPagina] = useState(0)
  const [porPagina, setPorPagina] = useState(10)

  if (itens.length === 0) {
    return (
      <Typography color="text.secondary" sx={{ p: 2 }}>
        {vazio}
      </Typography>
    )
  }

  const visiveis = itens.slice(pagina * porPagina, (pagina + 1) * porPagina)
  return (
    <>
      <TableContainer>
        <Table size="small">
          <TableHead>
            <TableRow>
              {colunas.map((coluna) => (
                <TableCell key={coluna.titulo} sx={{ fontWeight: 700, whiteSpace: 'nowrap' }}>
                  {coluna.titulo}
                </TableCell>
              ))}
            </TableRow>
          </TableHead>
          <TableBody>
            {visiveis.map((item, indice) => (
              <TableRow key={pagina * porPagina + indice} hover>
                {colunas.map((coluna) => (
                  <TableCell key={coluna.titulo}>{coluna.valor(item)}</TableCell>
                ))}
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableContainer>
      <TablePagination
        component="div"
        count={itens.length}
        page={pagina}
        onPageChange={(_, nova) => setPagina(nova)}
        rowsPerPage={porPagina}
        onRowsPerPageChange={(e) => {
          setPorPagina(Number(e.target.value))
          setPagina(0)
        }}
        rowsPerPageOptions={[10, 25, 50, 100]}
        labelRowsPerPage="Por página"
        labelDisplayedRows={({ from, to, count }) => `${from}–${to} de ${count}`}
      />
    </>
  )
}

const COLUNAS_DE_ERRO: Coluna<ErroDeLinha>[] = [
  { titulo: 'Linha', valor: (e) => e.linha },
  { titulo: 'Motivo', valor: (e) => e.mensagem },
]

const COLUNAS_DE_ALUNO: Coluna<AlunoDoRelatorio>[] = [
  { titulo: 'ID SIMADE', valor: (a) => a.idDoAluno },
  { titulo: 'Nome', valor: (a) => a.nome },
  { titulo: 'Turma', valor: (a) => a.idTurma },
]

type Aba = 'erros' | 'duplicadas' | 'novos' | 'semResponsavel'

interface Props {
  resultado: ResultadoDaImportacao
  // Linha extra no cabeçalho, como o botão de fechar.
  acao?: ReactNode
}

function RelatorioDaImportacao({ resultado, acao }: Props) {
  const invalidas = resultado.erros.filter((e) => e.tipo === 'INVALIDA')
  const duplicadas = resultado.erros.filter((e) => e.tipo === 'DUPLICADA')
  // Abre na aba que mais pede atenção.
  const [aba, setAba] = useState<Aba>(
    invalidas.length > 0 ? 'erros' : duplicadas.length > 0 ? 'duplicadas' : 'novos',
  )

  const importadoEm = new Date(resultado.dataHora).toLocaleString('pt-BR', {
    dateStyle: 'short',
    timeStyle: 'short',
  })
  const tudoCerto = invalidas.length === 0 && duplicadas.length === 0

  return (
    <Paper variant="outlined" sx={{ p: { xs: 2, sm: 3 } }}>
      <Box sx={{ display: 'flex', gap: 1, alignItems: 'flex-start', mb: 2 }}>
        <Box sx={{ flexGrow: 1, minWidth: 0 }}>
          <Typography variant="h6" component="h2" sx={{ wordBreak: 'break-all' }}>
            {resultado.nomeArquivo}
          </Typography>
          <Typography variant="body2" color="text.secondary">
            Período {formatarPeriodo({ inicio: resultado.periodoInicio, fim: resultado.periodoFim })} · importado em{' '}
            {importadoEm}
            {resultado.usuario && ` por ${resultado.usuario}`}
          </Typography>
        </Box>
        {acao}
      </Box>

      <Alert severity={tudoCerto ? 'success' : 'warning'} sx={{ mb: 2 }}>
        {tudoCerto
          ? `Todas as ${resultado.totalDeLinhas.toLocaleString('pt-BR')} linhas foram importadas.`
          : `${resultado.linhasValidas.toLocaleString('pt-BR')} de ${resultado.totalDeLinhas.toLocaleString('pt-BR')} linhas foram importadas. As demais estão listadas abaixo com o motivo.`}
      </Alert>

      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: { xs: 'repeat(2, 1fr)', sm: 'repeat(4, 1fr)' },
          gap: 1.5,
          mb: 3,
        }}
      >
        <Indicador rotulo="Linhas na planilha" valor={resultado.totalDeLinhas} />
        <Indicador rotulo="Importadas" valor={resultado.linhasValidas} />
        <Indicador rotulo="Com erro" valor={resultado.linhasComErro} destaque="error" />
        <Indicador rotulo="Duplicadas" valor={resultado.linhasDuplicadas} destaque="warning" />
        <Indicador rotulo="Alunos novos" valor={resultado.alunosCriados} />
        <Indicador rotulo="Alunos atualizados" valor={resultado.alunosAtualizados} />
        <Indicador rotulo="Turmas novas" valor={resultado.turmasCriadas} />
        <Indicador rotulo="Sem responsável" valor={resultado.alunosSemResponsavel} destaque="warning" />
      </Box>

      <Tabs
        value={aba}
        onChange={(_, nova: Aba) => setAba(nova)}
        variant="scrollable"
        allowScrollButtonsMobile
        sx={{ borderBottom: 1, borderColor: 'divider' }}
      >
        <Tab value="erros" label={`Erros (${invalidas.length.toLocaleString('pt-BR')})`} />
        <Tab value="duplicadas" label={`Duplicadas (${duplicadas.length.toLocaleString('pt-BR')})`} />
        <Tab value="novos" label={`Alunos novos (${resultado.alunosNovos.length.toLocaleString('pt-BR')})`} />
        <Tab value="semResponsavel" label={`Sem responsável (${resultado.semResponsavel.length.toLocaleString('pt-BR')})`} />
      </Tabs>

      {/* A key reinicia a paginação ao trocar de aba. */}
      {aba === 'erros' && (
        <TabelaPaginada key="erros" itens={invalidas} colunas={COLUNAS_DE_ERRO} vazio="Nenhuma linha com erro." />
      )}
      {aba === 'duplicadas' && (
        <TabelaPaginada
          key="duplicadas"
          itens={duplicadas}
          colunas={COLUNAS_DE_ERRO}
          vazio="Nenhum aluno repetido na planilha."
        />
      )}
      {aba === 'novos' && (
        <TabelaPaginada
          key="novos"
          itens={resultado.alunosNovos}
          colunas={COLUNAS_DE_ALUNO}
          vazio="Todos os alunos da planilha já estavam cadastrados."
        />
      )}
      {aba === 'semResponsavel' && (
        <TabelaPaginada
          key="semResponsavel"
          itens={resultado.semResponsavel}
          colunas={COLUNAS_DE_ALUNO}
          vazio="Todos os alunos da planilha têm responsável cadastrado."
        />
      )}
    </Paper>
  )
}

export default RelatorioDaImportacao
