import { Navigate, Route, Routes } from 'react-router'
import { DashboardPage, SessionDashboardPage } from '../pages/DashboardPage'
import { TechnicalCatalogPage } from '../pages/TechnicalCatalogPage'
import { TechnicalEstablishmentPage } from '../pages/TechnicalEstablishmentPage'
import { HomePage } from '../pages/HomePage'
import { AuthPage } from '../pages/AuthPage'
import { RequireAnalyst } from '../auth/RequireAnalyst'
import { EstablishmentPage } from '../pages/EstablishmentPage'
import { ModerationPage } from '../pages/ModerationPage'
import { RequireModerator } from '../auth/RequireModerator'
import { RequireAdmin } from '../auth/RequireAdmin'
import { StaffManagementPage } from '../pages/StaffManagementPage'
import { EstablishmentManagementPage } from '../pages/EstablishmentManagementPage'
import { DeviceManagementPage } from '../pages/DeviceManagementPage'
import { PerceptualAnalysisPage } from '../pages/PerceptualAnalysisPage'
import { LiveAcquisitionPage } from '../pages/LiveAcquisitionPage'
import { AcousticHistoryPage } from '../pages/AcousticHistoryPage'
import { RequireAuthentication } from '../auth/RequireAuthentication'
import { RequireEstablishmentManager } from '../auth/RequireEstablishmentManager'
import { ManagedEstablishmentPage } from '../pages/ManagedEstablishmentPage'
import { ProfilePage } from '../pages/ProfilePage'
import { SimulatedVideoPage } from '../pages/SimulatedVideoPage'

export function AppRoutes() {
  return <Routes>
    <Route path="/" element={<HomePage />} />
    <Route path="/login" element={<AuthPage mode="login" />} />
    <Route path="/cadastro" element={<AuthPage mode="register" />} />
    <Route path="/perfil" element={<RequireAuthentication><ProfilePage /></RequireAuthentication>} />
    <Route path="/locais/:establishmentId" element={<RequireAuthentication><EstablishmentPage /></RequireAuthentication>} />
    <Route path="/gerenciar-local" element={<RequireEstablishmentManager><ManagedEstablishmentPage /></RequireEstablishmentManager>} />
    <Route path="/dashboard" element={<RequireAnalyst><TechnicalCatalogPage /></RequireAnalyst>} />
    <Route path="/dashboard/demo" element={<RequireAnalyst><DashboardPage /></RequireAnalyst>} />
    <Route path="/dashboard/simulacao" element={<RequireAdmin><SimulatedVideoPage /></RequireAdmin>} />
    <Route path="/dashboard/locais/:establishmentId" element={<RequireAnalyst><TechnicalEstablishmentPage /></RequireAnalyst>} />
    <Route path="/dashboard/locais/:establishmentId/ao-vivo" element={<RequireAnalyst><LiveAcquisitionPage /></RequireAnalyst>} />
    <Route path="/dashboard/locais/:establishmentId/historico" element={<RequireAnalyst><AcousticHistoryPage /></RequireAnalyst>} />
    <Route path="/dashboard/locais/:establishmentId/percepcoes" element={<RequireAnalyst><PerceptualAnalysisPage /></RequireAnalyst>} />
    <Route path="/dashboard/sessoes/:sessionId" element={<RequireAnalyst><SessionDashboardPage /></RequireAnalyst>} />
    <Route path="/moderacao" element={<RequireModerator><ModerationPage /></RequireModerator>} />
    <Route path="/admin/equipe" element={<RequireAdmin><StaffManagementPage /></RequireAdmin>} />
    <Route path="/admin/locais" element={<RequireAdmin><EstablishmentManagementPage /></RequireAdmin>} />
    <Route path="/admin/dispositivos" element={<RequireAdmin><DeviceManagementPage /></RequireAdmin>} />
    <Route path="*" element={<Navigate to="/" replace />} />
  </Routes>
}
