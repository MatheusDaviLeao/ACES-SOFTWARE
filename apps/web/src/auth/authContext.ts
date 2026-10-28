import { createContext } from 'react'
import type { AuthenticatedUser, LoginRequest, RegisterRequest } from '@aces/shared'

export interface AuthContextValue {
  user: AuthenticatedUser | null
  token: string | null
  isLoading: boolean
  login: (request: LoginRequest) => Promise<void>
  register: (request: RegisterRequest) => Promise<void>
  logout: () => void
}

export const AuthContext = createContext<AuthContextValue | null>(null)
