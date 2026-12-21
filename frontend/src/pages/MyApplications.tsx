import { useEffect, useState } from 'react'
import { Card, Table, Tag, message } from 'antd'
import type { TableColumnsType } from 'antd'
import { Link } from 'react-router-dom'
import { fmt, get, joinStatusLabel } from '../api'
import type { JoinApplication } from '../api'

export default function MyApplications() {
  const [list, setList] = useState<JoinApplication[]>([])
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    setLoading(true)
    get<JoinApplication[]>('/applications/my')
      .then(setList)
      .catch((e) => message.error((e as Error).message))
      .finally(() => setLoading(false))
  }, [])

  const columns: TableColumnsType<JoinApplication> = [
    {
      title: '团队',
      dataIndex: ['team', 'name'],
      render: (v: string, r) => <Link to={`/teams/${r.team.id}`}>{v}</Link>,
    },
    {
      title: '关联活动',
      dataIndex: ['team', 'activity', 'title'],
      render: (v, r) => (r.team.activity ? v : '—'),
    },
    { title: '申请说明', dataIndex: 'message', ellipsis: true, render: (v) => v || '—' },
    {
      title: '状态',
      dataIndex: 'status',
      width: 90,
      render: (s: string) => {
        const m = joinStatusLabel[s]
        return <Tag color={m?.color}>{m?.label ?? s}</Tag>
      },
    },
    { title: '申请时间', dataIndex: 'createdAt', width: 160, render: (v) => fmt(v) },
  ]

  return (
    <Card title="我的加入团队申请">
      <Table rowKey="id" loading={loading} columns={columns} dataSource={list} pagination={{ pageSize: 10 }} />
    </Card>
  )
}
