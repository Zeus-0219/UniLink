import { createContext, useContext, useState } from 'react'
import type { ReactNode } from 'react'
import { get } from './api'
import type { User } from './api'

interface AuthContextValue {
  user: User | null
  login: (token: string, user: User) => void
  logout: () => void
  refresh: () => Promise<void>
}

const AuthContext = createContext<AuthContextValue>({
  user: null,
  login: () => {},
  logout: () => {},
  refresh: async () => {},
})

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(() => {
    const raw = localStorage.getItem('user')
    try {
      return raw ? (JSON.parse(raw) as User) : null
    } catch {
      return null
    }
  })

  const login = (token: string, u: User) => {
    localStorage.setItem('token', token)
    localStorage.setItem('user', JSON.stringify(u))
    setUser(u)
  }

  const logout = () => {
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    setUser(null)
  }

  /** 重新拉取当前用户（如修改档案后） */
  const refresh = async () => {
    const u = await get<User>('/auth/me')
    localStorage.setItem('user', JSON.stringify(u))
    setUser(u)
  }

  return (
    <AuthContext.Provider value={{ user, login, logout, refresh }}>
      {children}
    </AuthContext.Provider>
  )
}

export const useAuth = () => useContext(AuthContext)
