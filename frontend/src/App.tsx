import { BrowserRouter, Navigate, Outlet, Route, Routes } from 'react-router-dom'
import { AuthProvider, useAuth } from './auth'
import Layout from './components/Layout'
import Login from './pages/Login'
import Register from './pages/Register'
import ActivityList from './pages/ActivityList'
import ActivityDetail from './pages/ActivityDetail'
import MyRegistrations from './pages/MyRegistrations'
import TeamList from './pages/TeamList'
import TeamCreate from './pages/TeamCreate'
import TeamDetail from './pages/TeamDetail'
import MyApplications from './pages/MyApplications'
import Profile from './pages/Profile'
import Checkin from './pages/Checkin'
import Admin from './pages/Admin'

/** 登录保护：未登录跳转登录页 */
function RequireAuth() {
  const { user } = useAuth()
  if (!user) return <Navigate to="/login" replace />
  return <Outlet />
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          {/* 签到页独立于布局（扫码直达） */}
          <Route path="/checkin" element={<Checkin />} />
          <Route element={<RequireAuth />}>
            <Route element={<Layout />}>
              <Route path="/" element={<Navigate to="/activities" replace />} />
              <Route path="/activities" element={<ActivityList />} />
              <Route path="/activities/:id" element={<ActivityDetail />} />
              <Route path="/my/registrations" element={<MyRegistrations />} />
              <Route path="/teams" element={<TeamList />} />
              <Route path="/teams/create" element={<TeamCreate />} />
              <Route path="/teams/:id" element={<TeamDetail />} />
              <Route path="/my/applications" element={<MyApplications />} />
              <Route path="/profile" element={<Profile />} />
              <Route path="/admin" element={<Admin />} />
              <Route path="*" element={<Navigate to="/activities" replace />} />
            </Route>
          </Route>
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}
