import { Route, Routes } from 'react-router'
import { DashboardPage } from '../pages/DashboardPage'
import { HomePage } from '../pages/HomePage'

export function AppRoutes() {
  return <Routes><Route path="/" element={<HomePage />} /><Route path="/dashboard" element={<DashboardPage />} /></Routes>
}
