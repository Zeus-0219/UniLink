import { useCallback, useEffect, useState } from 'react'
import { Button, Card, Col, Popconfirm, Row, Space, Statistic, Table, Tabs, Tag, message } from 'antd'
import type { TableColumnsType } from 'antd'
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
  const [activities, setActivities] = useState<Activity[]>([])
  const [recruitments, setRecruitments] = useState<Recruitment[]>([])
  const [stats, setStats] = useState<PlatformStats | null>(null)
  const [keyword, setKeyword] = useState('')

  const load = useCallback(async () => {
    if (user?.role !== 'ADMIN') return
    try {
      const [u, a, r, s] = await Promise.all([
        get<User[]>('/admin/users', keyword ? { keyword } : {}),
        get<Activity[]>('/admin/activities'),
        get<Recruitment[]>('/admin/recruitments'),
        get<PlatformStats>('/admin/stats'),
      ])
      setUsers(u)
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

  return (
    <Card>
      <Tabs
        items={[
          {
            key: 'stats',
            label: '平台统计',
            children: stats ? (
              <Row gutter={16}>
                <Col span={4}>
                  <Statistic title="用户总数" value={stats.userCount} />
                </Col>
                <Col span={4}>
                  <Statistic title="学生数" value={stats.studentCount} />
                </Col>
                <Col span={4}>
                  <Statistic title="活动数" value={stats.activityCount} />
                </Col>
                <Col span={4}>
                  <Statistic title="团队数" value={stats.teamCount} />
                </Col>
                <Col span={4}>
                  <Statistic title="报名总数" value={stats.registrationCount} />
                </Col>
                <Col span={4}>
                  <Statistic title="签到总数" value={stats.checkinCount} />
                </Col>
              </Row>
            ) : null,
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
  )
}
