import axios from 'axios'
import dayjs from 'dayjs'

/** 后端统一响应：{ code, message, data } */
export interface ApiResp<T> {
  code: number
  message: string
  data: T
}

export const client = axios.create({ baseURL: 'http://localhost:8080/api' })

client.interceptors.request.use((cfg) => {
  const token = localStorage.getItem('token')
  if (token) cfg.headers.Authorization = `Bearer ${token}`
  return cfg
})

client.interceptors.response.use(
  (res) => res,
  (err) => {
    // 401：登录过期，清理本地状态回登录页
    if (err.response?.status === 401 && !location.pathname.startsWith('/login')) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      location.href = '/login'
    }
    const msg = err.response?.data?.message || err.message || '网络错误，请稍后重试'
    return Promise.reject(new Error(msg))
  },
)

export async function get<T>(url: string, params?: Record<string, unknown>): Promise<T> {
  const res = await client.get<ApiResp<T>>(url, { params })
  return res.data.data
}

export async function post<T>(url: string, data?: unknown): Promise<T> {
  const res = await client.post<ApiResp<T>>(url, data)
  return res.data.data
}

export async function put<T>(url: string, data?: unknown): Promise<T> {
  const res = await client.put<ApiResp<T>>(url, data)
  return res.data.data
}

export async function del<T>(url: string): Promise<T> {
  const res = await client.delete<ApiResp<T>>(url)
  return res.data.data
}

// ==================== 业务类型定义 ====================

export type Role = 'STUDENT' | 'ORGANIZER' | 'ADMIN'

export interface Skill {
  name: string
  level: number
}

export interface User {
  id: number
  username: string
  nickname: string | null
  role: Role
  major?: string | null
  interests?: string | null
  expectedRole?: string | null
  availableTimes?: string | null
  status?: string
  skills?: Skill[]
}

export type ActivityStatus = 'DRAFT' | 'PUBLISHED' | 'CANCELLED'
export type ParticipationMode = 'INDIVIDUAL' | 'TEAM' | 'EITHER'

export interface Activity {
  id: number
  title: string
  type: string
  description?: string | null
  startTime?: string | null
  endTime?: string | null
  location?: string | null
  regStartTime?: string | null
  regDeadline?: string | null
  maxParticipants: number
  participationMode: ParticipationMode
  teamMinSize?: number | null
  teamMaxSize?: number | null
  status: ActivityStatus
  organizer: User
  createdAt?: string
}

export type RegStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'WAITLIST' | 'CANCELLED'

export interface Registration {
  id: number
  activity: Activity
  user: User
  regType: 'INDIVIDUAL' | 'TEAM'
  status: RegStatus
  note?: string | null
  createdAt: string
  reviewedAt?: string | null
  teamId?: number | null
  teamName?: string | null
}

export interface TeamMember {
  id: number
  user: User
  teamRole?: string | null
  joinedAt: string
}

export interface Team {
  id: number
  name: string
  description?: string | null
  activity?: Activity | null
  leader: User
  maxSize: number
  createdAt?: string
  members: TeamMember[]
}

export interface Recruitment {
  id: number
  teamId?: number | null
  teamName?: string | null
  requiredSkills?: string | null
  requiredRole?: string | null
  requiredInterests?: string | null
  requiredTimes?: string | null
  headcount: number
  note?: string | null
  status: 'OPEN' | 'CLOSED'
  createdAt: string
}

export interface JoinApplication {
  id: number
  team: Team
  user: User
  message?: string | null
  status: 'PENDING' | 'APPROVED' | 'REJECTED'
  createdAt: string
  processedAt?: string | null
}

export interface MatchCandidate {
  userId: number
  nickname: string | null
  username: string
  major?: string | null
  skills: string[]
  expectedRole?: string | null
  interests?: string | null
  availableTimes?: string | null
  score: number
  level: string
  reasons: string[]
}

export interface CheckinRecord {
  id: number
  activity: Activity
  user: User
  checkinAt: string
}

// ==================== 展示工具 ====================

export const fmt = (dt?: string | null): string => (dt ? dayjs(dt).format('YYYY-MM-DD HH:mm') : '—')

export const regStatusLabel: Record<string, { label: string; color: string }> = {
  PENDING: { label: '待审核', color: 'orange' },
  APPROVED: { label: '已通过', color: 'green' },
  REJECTED: { label: '已拒绝', color: 'red' },
  WAITLIST: { label: '候补中', color: 'blue' },
  CANCELLED: { label: '已取消', color: 'default' },
}

export const activityStatusLabel: Record<string, { label: string; color: string }> = {
  DRAFT: { label: '草稿', color: 'default' },
  PUBLISHED: { label: '报名中', color: 'green' },
  CANCELLED: { label: '已取消', color: 'red' },
}

export const joinStatusLabel: Record<string, { label: string; color: string }> = {
  PENDING: { label: '待处理', color: 'orange' },
  APPROVED: { label: '已通过', color: 'green' },
  REJECTED: { label: '已拒绝', color: 'red' },
}

export const participationModeLabel: Record<string, string> = {
  INDIVIDUAL: '个人报名',
  TEAM: '团队报名',
  EITHER: '个人 / 团队均可',
}

export const roleLabel: Record<string, string> = {
  STUDENT: '学生',
  ORGANIZER: '活动组织者',
  ADMIN: '管理员',
}
