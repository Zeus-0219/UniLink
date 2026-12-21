import { useEffect, useState } from 'react'
import { Button, Card, Popconfirm, Table, Tag, message } from 'antd'
import type { TableColumnsType } from 'antd'
import { Link } from 'react-router-dom'
import { fmt, get, post, regStatusLabel } from '../api'
import type { Registration } from '../api'

export default function MyRegistrations() {
  const [list, setList] = useState<Registration[]>([])
  const [loading, setLoading] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      setList(await get<Registration[]>('/registrations/my'))
    } catch (e) {
      message.error((e as Error).message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    load()
  }, [])

  const doCancel = async (id: number) => {
    try {
      await post(`/registrations/${id}/cancel`)
      message.success('已取消报名')
      load()
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  const columns: TableColumnsType<Registration> = [
    {
      title: '活动名称',
      dataIndex: ['activity', 'title'],
      render: (v: string, r) => <Link to={`/activities/${r.activity.id}`}>{v}</Link>,
    },
    { title: '类型', dataIndex: ['activity', 'type'], width: 80 },
    {
      title: '报名类型',
      dataIndex: 'regType',
      width: 100,
      render: (v: string, r) => (v === 'TEAM' ? `团队：${r.teamName ?? '—'}` : '个人'),
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 90,
      render: (s: string) => {
        const m = regStatusLabel[s]
        return <Tag color={m?.color}>{m?.label ?? s}</Tag>
      },
    },
    { title: '提交时间', dataIndex: 'createdAt', width: 160, render: (v) => fmt(v) },
    {
      title: '操作',
      width: 100,
      render: (_, r) =>
        ['PENDING', 'WAITLIST', 'APPROVED'].includes(r.status) ? (
          <Popconfirm title="确定取消该报名吗？" onConfirm={() => doCancel(r.id)}>
            <Button size="small" danger>
              取消报名
            </Button>
          </Popconfirm>
        ) : (
          '—'
        ),
    },
  ]

  return (
    <Card title="我的报名">
      <Table
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={list}
        pagination={{ pageSize: 10 }}
      />
    </Card>
  )
}
