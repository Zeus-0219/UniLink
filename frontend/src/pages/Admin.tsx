import { useCallback, useEffect, useState } from 'react'
import {
  Button,
  Card,
  Col,
  Popconfirm,
  Progress,
  Row,
  Space,
  Statistic,
  Table,
  Tabs,
  Tag,
  message,
} from 'antd'
import type { TableColumnsType } from 'antd'
import {
  CalendarOutlined,
  CheckCircleOutlined,
  FileDoneOutlined,
  TeamOutlined,
  UserOutlined,
} from '@ant-design/icons'
import { get, post } from '../api'
import type { Activity, Recruitment, User } from '../api'
import { activityStatusLabel, fmt, roleLabel } from '../api'
import { useAuth } from '../auth'

interface PlatformStats {
  userCount: number
  studentCount: number
  activityCount: number
  teamCount: number
  registrationCount: number
  checkinCount: number
}

export default function Admin() {
  const { user } = useAuth()
  const [users, setUsers] = useState<User[]>([])
  const [allUsers, setAllUsers] = useState<User[]>([])
  const [activities, setActivities] = useState<Activity[]>([])
  const [recruitments, setRecruitments] = useState<Recruitment[]>([])
  const [stats, setStats] = useState<PlatformStats | null>(null)
  const [keyword, setKeyword] = useState('')

  const load = useCallback(async () => {
    if (user?.role !== 'ADMIN') return
    try {
      const [u, all, a, r, s] = await Promise.all([
        get<User[]>('/admin/users', keyword ? { keyword } : {}),
        get<User[]>('/admin/users'),
        get<Activity[]>('/admin/activities'),
        get<Recruitment[]>('/admin/recruitments'),
        get<PlatformStats>('/admin/stats'),
      ])
      setUsers(u)
      setAllUsers(all)
      setActivities(a)
      setRecruitments(r)
      setStats(s)
    } catch (e) {
      message.error((e as Error).message)
    }
  }, [user, keyword])

  useEffect(() => {
    load()
  }, [load])

  const setUserStatus = async (u: User, status: 'ACTIVE' | 'DISABLED') => {
    try {
      await post(`/admin/users/${u.id}/status`, { status })
      message.success(status === 'DISABLED' ? '账号已禁用' : '账号已启用')
      load()
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  const cancelActivity = async (a: Activity) => {
    try {
      await post(`/admin/activities/${a.id}/cancel`)
      message.success('活动已下架')
      load()
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  if (user?.role !== 'ADMIN') {
    return <Card>仅管理员可访问后台管理。</Card>
  }

  const userColumns: TableColumnsType<User> = [
    { title: '账号', dataIndex: 'username' },
    { title: '昵称', dataIndex: 'nickname', render: (v) => v || '—' },
    {
      title: '角色',
      dataIndex: 'role',
      width: 100,
      render: (v: string) => (
        <Tag color={v === 'ADMIN' ? 'purple' : v === 'ORGANIZER' ? 'blue' : 'green'}>
          {roleLabel[v]}
        </Tag>
      ),
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 90,
      render: (v: string) => (v === 'ACTIVE' ? <Tag color="green">正常</Tag> : <Tag color="red">禁用</Tag>),
    },
    {
      title: '操作',
      width: 90,
      render: (_, r) =>
        r.role !== 'ADMIN' &&
        (r.status === 'ACTIVE' ? (
          <Popconfirm title="确定禁用该账号？" onConfirm={() => setUserStatus(r, 'DISABLED')}>
            <Button size="small" danger>
              禁用
            </Button>
          </Popconfirm>
        ) : (
          <Button size="small" onClick={() => setUserStatus(r, 'ACTIVE')}>
            启用
          </Button>
        )),
    },
  ]

  const activityColumns: TableColumnsType<Activity> = [
    { title: '活动名称', dataIndex: 'title', ellipsis: true },
    { title: '类型', dataIndex: 'type', width: 80 },
    {
      title: '状态',
      dataIndex: 'status',
      width: 90,
      render: (s: string) => {
        const m = activityStatusLabel[s]
        return <Tag color={m?.color}>{m?.label ?? s}</Tag>
      },
    },
    {
      title: '组织者',
      dataIndex: ['organizer', 'nickname'],
      render: (v, r) => v || r.organizer.username,
    },
    { title: '创建时间', dataIndex: 'createdAt', width: 160, render: (v) => fmt(v) },
    {
      title: '操作',
      width: 100,
      render: (_, r) =>
        r.status !== 'CANCELLED' && (
          <Popconfirm title="确定下架该违规活动？" onConfirm={() => cancelActivity(r)}>
            <Button size="small" danger>
              下架
            </Button>
          </Popconfirm>
        ),
    },
  ]

  const metrics = [
    { label: '用户总数', value: stats?.userCount ?? 0, hint: '平台注册用户', icon: <UserOutlined />, color: '#7656c9' },
    { label: '学生人数', value: stats?.studentCount ?? 0, hint: '学生账号', icon: <TeamOutlined />, color: '#4389df' },
    { label: '活动总数', value: stats?.activityCount ?? 0, hint: '平台活动', icon: <CalendarOutlined />, color: '#ed8a4c' },
    { label: '团队总数', value: stats?.teamCount ?? 0, hint: '已创建团队', icon: <TeamOutlined />, color: '#31a589' },
    { label: '报名总数', value: stats?.registrationCount ?? 0, hint: '累计活动报名', icon: <FileDoneOutlined />, color: '#e15d87' },
    { label: '签到总数', value: stats?.checkinCount ?? 0, hint: '累计活动签到', icon: <CheckCircleOutlined />, color: '#39a985' },
  ]

  const activityTypes = Array.from(new Set(activities.map((activity) => activity.type)))
    .map((type) => ({
      label: type,
      count: activities.filter((activity) => activity.type === type).length,
    }))
    .sort((a, b) => b.count - a.count)
  const maxActivityTypeCount = Math.max(1, ...activityTypes.map((item) => item.count))
  const roleBreakdown = [
    { label: '学生', count: allUsers.filter((item) => item.role === 'STUDENT').length, color: '#4389df' },
    { label: '活动组织者', count: allUsers.filter((item) => item.role === 'ORGANIZER').length, color: '#ed8a4c' },
    { label: '管理员', count: allUsers.filter((item) => item.role === 'ADMIN').length, color: '#7656c9' },
  ]
  const totalRoleCount = Math.max(1, allUsers.length)
  const activityStatuses = [
    { label: '报名中', count: activities.filter((item) => item.status === 'PUBLISHED').length, color: '#31a589' },
    { label: '草稿', count: activities.filter((item) => item.status === 'DRAFT').length, color: '#8b9490' },
    { label: '已取消', count: activities.filter((item) => item.status === 'CANCELLED').length, color: '#e15d67' },
  ]
  const recruitmentStatuses = [
    { label: '招募中', count: recruitments.filter((item) => item.status === 'OPEN').length, color: '#31a589' },
    { label: '已关闭', count: recruitments.filter((item) => item.status === 'CLOSED').length, color: '#8b9490' },
  ]

  return (
    <div className="admin-dashboard">
      <header className="admin-dashboard-heading">
        <div>
          <span>PLATFORM OVERVIEW</span>
          <h1>平台数据概览</h1>
          <p>查看平台运营数据与内容管理情况</p>
        </div>
        <Button onClick={load}>刷新数据</Button>
      </header>
      <Card className="admin-dashboard-card">
      <Tabs
        items={[
          {
            key: 'stats',
            label: '平台统计',
            children: (
              <div className="admin-stats">
                <div className="admin-metric-grid">
                  {metrics.map((metric) => (
                    <Card className="admin-metric-card" key={metric.label}>
                      <div className="admin-metric-top">
                        <span>{metric.label}</span>
                        <span className="admin-metric-icon" style={{ color: metric.color, background: `${metric.color}18` }}>
                          {metric.icon}
                        </span>
                      </div>
                      <Statistic value={metric.value} />
                      <span className="admin-metric-hint">{metric.hint}</span>
                    </Card>
                  ))}
                </div>
                <Row gutter={[16, 16]} className="admin-chart-grid">
                  <Col xs={24} lg={12}>
                    <Card title="活动类型分布" className="admin-chart-card">
                      {activityTypes.length ? (
                        <div className="admin-bar-chart">
                          {activityTypes.map((item, index) => (
                            <div className="admin-bar-item" key={item.label}>
                              <span className="admin-bar-value">{item.count}</span>
                              <div className="admin-bar-track">
                                <span
                                  className="admin-bar-fill"
                                  style={{
                                    height: `${Math.max(8, (item.count / maxActivityTypeCount) * 100)}%`,
                                    background: ['#7656c9', '#4389df', '#ed8a4c', '#31a589'][index % 4],
                                  }}
                                />
                              </div>
                              <span className="admin-bar-label">{item.label}</span>
                            </div>
                          ))}
                        </div>
                      ) : <div className="admin-chart-empty">暂无活动数据</div>}
                    </Card>
                  </Col>
                  <Col xs={24} lg={12}>
                    <Card title="用户角色分布" className="admin-chart-card">
                      <div className="admin-progress-list">
                        {roleBreakdown.map((item) => (
                          <div key={item.label}>
                            <div className="admin-progress-label">
                              <span>{item.label}</span>
                              <strong>{item.count}</strong>
                            </div>
                            <Progress
                              percent={Math.round((item.count / totalRoleCount) * 100)}
                              showInfo={false}
                              strokeColor={item.color}
                              trailColor="#f0f1f3"
                            />
                          </div>
                        ))}
                      </div>
                    </Card>
                  </Col>
                  <Col xs={24} lg={12}>
                    <Card title="活动状态" className="admin-chart-card">
                      <div className="admin-status-list">
                        {activityStatuses.map((item) => (
                          <div className="admin-status-item" key={item.label}>
                            <span className="admin-status-dot" style={{ background: item.color }} />
                            <span>{item.label}</span>
                            <strong>{item.count}</strong>
                          </div>
                        ))}
                      </div>
                    </Card>
                  </Col>
                  <Col xs={24} lg={12}>
                    <Card title="招募信息状态" className="admin-chart-card">
                      <div className="admin-status-list">
                        {recruitmentStatuses.map((item) => (
                          <div className="admin-status-item" key={item.label}>
                            <span className="admin-status-dot" style={{ background: item.color }} />
                            <span>{item.label}</span>
                            <strong>{item.count}</strong>
                          </div>
                        ))}
                      </div>
                    </Card>
                  </Col>
                </Row>
              </div>
            ),
          },
          {
            key: 'users',
            label: '用户管理',
            children: (
              <>
                <Space style={{ marginBottom: 12 }}>
                  <input
                    placeholder="按账号/昵称搜索"
                    value={keyword}
                    onChange={(e) => setKeyword(e.target.value)}
                    style={{ border: '1px solid #d9d9d9', borderRadius: 4, padding: '4px 8px' }}
                  />
                  <Button onClick={load}>搜索</Button>
                </Space>
                <Table rowKey="id" size="small" columns={userColumns} dataSource={users} pagination={{ pageSize: 8 }} />
              </>
            ),
          },
          {
            key: 'activities',
            label: '活动管理',
            children: (
              <Table
                rowKey="id"
                size="small"
                columns={activityColumns}
                dataSource={activities}
                pagination={{ pageSize: 8 }}
              />
            ),
          },
          {
            key: 'recruitments',
            label: '招募信息',
            children: (
              <Table
                rowKey="id"
                size="small"
                pagination={{ pageSize: 8 }}
                dataSource={recruitments}
                columns={[
                  { title: '团队', dataIndex: 'teamName' },
                  { title: '技能要求', dataIndex: 'requiredSkills', render: (v) => v || '—' },
                  { title: '目标角色', dataIndex: 'requiredRole', render: (v) => v || '—' },
                  { title: '人数', dataIndex: 'headcount', width: 70, align: 'center' },
                  {
                    title: '状态',
                    dataIndex: 'status',
                    width: 90,
                    render: (v: string) =>
                      v === 'OPEN' ? <Tag color="green">开放中</Tag> : <Tag>已关闭</Tag>,
                  },
                ]}
              />
            ),
          },
        ]}
      />
      </Card>
    </div>
  )
}
