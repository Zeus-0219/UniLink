import { useCallback, useEffect, useState } from 'react'
import {
  Button,
  Card,
  Input,
  Modal,
  Space,
  Table,
  Tabs,
  Tag,
  Typography,
  message,
} from 'antd'
import type { TableColumnsType } from 'antd'
import { Link, useNavigate } from 'react-router-dom'
import { fmt, get, post } from '../api'
import type { Recruitment, Team } from '../api'
import { useAuth } from '../auth'

export default function TeamList() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [all, setAll] = useState<Team[]>([])
  const [mine, setMine] = useState<Team[]>([])
  const [recruitments, setRecruitments] = useState<Recruitment[]>([])
  const [loading, setLoading] = useState(false)
  const [applyTeam, setApplyTeam] = useState<Team | null>(null)
  const [applyMsg, setApplyMsg] = useState('')

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const [allList, mineList, recList] = await Promise.all([
        get<Team[]>('/teams'),
        get<Team[]>('/teams', { mine: 'true' }),
        get<Recruitment[]>('/recruitments'),
      ])
      setAll(allList)
      setMine(mineList)
      setRecruitments(recList)
    } catch (e) {
      message.error((e as Error).message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const doApply = async () => {
    if (!applyTeam) return
    try {
      await post(`/teams/${applyTeam.id}/apply`, { message: applyMsg })
      message.success('申请已提交，等待团队负责人审核')
      setApplyTeam(null)
      setApplyMsg('')
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  const teamColumns = (isMine: boolean): TableColumnsType<Team> => [
    {
      title: '团队名称',
      dataIndex: 'name',
      render: (v: string, r) => <Link to={`/teams/${r.id}`}>{v}</Link>,
    },
    {
      title: '关联活动',
      dataIndex: ['activity', 'title'],
      render: (v, r) =>
        r.activity ? <Link to={`/activities/${r.activity.id}`}>{v}</Link> : '—',
    },
    {
      title: '负责人',
      dataIndex: ['leader', 'nickname'],
      render: (v, r) => v || r.leader.username,
    },
    {
      title: '成员',
      width: 100,
      align: 'center',
      render: (_, r) => `${r.members.length}/${r.maxSize}`,
    },
    {
      title: '招募中',
      width: 90,
      render: (_, r) =>
        recruitments.some((x) => x.teamId === r.id && x.status === 'OPEN') ? (
          <Tag color="green">招募中</Tag>
        ) : (
          '—'
        ),
    },
    { title: '创建时间', dataIndex: 'createdAt', width: 160, render: (v) => fmt(v) },
    {
      title: '操作',
      width: 150,
      render: (_, r) => {
        const isMember = r.members.some((m) => m.user.id === user?.id)
        return (
          <Space>
            {!isMine && !isMember && r.members.length < r.maxSize && (
              <Button size="small" type="primary" onClick={() => setApplyTeam(r)}>
                申请加入
              </Button>
            )}
            <Button size="small" type="link" onClick={() => navigate(`/teams/${r.id}`)}>
              详情
            </Button>
          </Space>
        )
      },
    },
  ]

  return (
    <div>
      <section className="section-heading section-heading-teams">
        <span>Team Plaza</span>
        <h1>团队广场</h1>
        <p>找到合适伙伴，一起完成校园项目与活动。</p>
      </section>
      <Card>
        <Typography.Paragraph type="secondary" style={{ marginBottom: 8 }}>
          团队广场：浏览围绕活动组建的团队与开放中的招募信息
        </Typography.Paragraph>
        <Tabs
          items={[
            {
              key: 'all',
              label: '全部团队',
              children: (
                <Table
                  rowKey="id"
                  loading={loading}
                  columns={teamColumns(false)}
                  dataSource={all}
                  pagination={{ pageSize: 8 }}
                />
              ),
            },
            {
              key: 'mine',
              label: '我的团队',
              children: (
                <>
                  {user?.role === 'STUDENT' && (
                    <Button
                      type="primary"
                      style={{ marginBottom: 12 }}
                      onClick={() => navigate('/teams/create')}
                    >
                      创建团队
                    </Button>
                  )}
                  <Table
                    rowKey="id"
                    columns={teamColumns(true)}
                    dataSource={mine}
                    pagination={{ pageSize: 8 }}
                  />
                </>
              ),
            },
          ]}
        />
      </Card>

      <Card title="开放中的招募信息" style={{ marginTop: 16 }}>
        <Table
          rowKey="id"
          size="small"
          pagination={{ pageSize: 5 }}
          dataSource={recruitments}
          columns={[
            {
              title: '团队',
              dataIndex: 'teamName',
              render: (v, r) =>
                r.teamId ? <Link to={`/teams/${r.teamId}`}>{v}</Link> : v,
            },
            { title: '技能要求', dataIndex: 'requiredSkills', render: (v) => v || '—' },
            { title: '目标角色', dataIndex: 'requiredRole', width: 110, render: (v) => v || '—' },
            { title: '需要时间', dataIndex: 'requiredTimes', width: 110, render: (v) => v || '—' },
            { title: '招募人数', dataIndex: 'headcount', width: 90, align: 'center' },
            { title: '说明', dataIndex: 'note', ellipsis: true },
          ]}
        />
      </Card>

      <Modal
        title={`申请加入团队：${applyTeam?.name ?? ''}`}
        open={!!applyTeam}
        onOk={doApply}
        onCancel={() => setApplyTeam(null)}
        okText="提交申请"
      >
        <Input.TextArea
          rows={3}
          value={applyMsg}
          onChange={(e) => setApplyMsg(e.target.value)}
          placeholder="申请说明：介绍你的技能、可参与时间等（选填）"
        />
      </Modal>
    </div>
  )
}
