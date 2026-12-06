import { Navigate, Route, Routes } from 'react-router'
import Layout from './components/Layout.tsx'
import Login from './components/Login/Login.tsx'
import ProtectedRoute from './components/ProtectedRoute/ProtectedRoute.tsx'
import Alunos from './pages/Alunos.tsx'
import CadastrarUsuario from './pages/CadastrarUsuario.tsx'
import Filas from './pages/Filas.tsx'
import Mensagens from './pages/Mensagens.tsx'
import ImportarFrequencias from './pages/ImportarFrequencias.tsx'
import ModelosDeMensagem from './pages/ModelosDeMensagem.tsx'
import PrepararEnvio from './pages/PrepararEnvio.tsx'
import RegrasIrregularidade from './pages/RegrasIrregularidade.tsx'
import Turmas from './pages/Turmas.tsx'
import useToken from './regras/useToken.ts'

function App() {
  const { token, expirou, setToken, removeToken } = useToken()

  return (
    <Routes>
      <Route
        path="/login"
        element={token ? <Navigate to="/" replace /> : <Login setToken={setToken} sessaoExpirada={expirou} />}
      />
      <Route
        element={
          <ProtectedRoute token={token}>
            <Layout onSair={removeToken} />
          </ProtectedRoute>
        }
      >
        <Route index element={<Navigate to="/importar" replace />} />
        <Route path="importar" element={<ImportarFrequencias />} />
        <Route path="alunos" element={<Alunos />} />
        <Route path="turmas" element={<Turmas />} />
        <Route path="envio" element={<PrepararEnvio />} />
        <Route path="filas" element={<Filas />} />
        <Route path="mensagens" element={<Mensagens />} />
        <Route path="regras" element={<RegrasIrregularidade />} />
        <Route path="modelos" element={<ModelosDeMensagem />} />
        <Route path="usuarios/novo" element={<CadastrarUsuario />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

export default App
