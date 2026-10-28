import { Route, Routes } from 'react-router'
import { DashboardPage } from '../pages/DashboardPage'
import { HomePage } from '../pages/HomePage'
import { AuthPage } from '../pages/AuthPage'
import { RequireAnalyst } from '../auth/RequireAnalyst'

export function AppRoutes() {
  return <Routes>
    <Route path="/" element={<HomePage />} />
    <Route path="/login" element={<AuthPage mode="login" />} />
    <Route path="/cadastro" element={<AuthPage mode="register" />} />
    <Route path="/dashboard" element={<RequireAnalyst><DashboardPage /></RequireAnalyst>} />
  </Routes>
}
