import { useCallback, useEffect, useState } from 'react'
import {
  Alert,
  Button,
  Card,
  Descriptions,
  Form,
  Input,
  InputNumber,
  Modal,
  Popconfirm,
  Progress,
  Space,
  Table,
  Tag,
  Typography,
  message,
} from 'antd'
import type { TableColumnsType } from 'antd'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { del, fmt, get, post } from '../api'
import type { JoinApplication, MatchCandidate, Recruitment, Team } from '../api'
import { useAuth } from '../auth'

interface RecruitmentForm {
  requiredSkills?: string
  requiredRole?: string
  requiredInterests?: string
  requiredTimes?: string
  headcount: number
  note?: string
}

interface AiParseResp {
  enabled: boolean
  skills?: string[]
  role?: string | null
  interests?: string | null
  times?: string | null
  headcount?: number | null
  message: string
}

export default function TeamDetail() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const { user } = useAuth()
  const [team, setTeam] = useState<Team | null>(null)
  const [recruitments, setRecruitments] = useState<Recruitment[]>([])
  const [applications, setApplications] = useState<JoinApplication[]>([])
  const [candidates, setCandidates] = useState<MatchCandidate[] | null>(null)
  const [recModalOpen, setRecModalOpen] = useState(false)
  const [aiText, setAiText] = useState('')
  const [aiParsing, setAiParsing] = useState(false)
  const [loadingMatch, setLoadingMatch] = useState(false)
  const [form] = Form.useForm<RecruitmentForm>()

  const isLeader = !!user && !!team && team.leader.id === user.id
  const isMember = !!user && !!team && team.members.some((m) => m.user.id === user.id)

  const load = useCallback(async () => {
    if (!id) return
    try {
      setTeam(await get<Team>(`/teams/${id}`))
      setRecruitments(await get<Recruitment[]>(`/teams/${id}/recruitments`))
    } catch (e) {
      message.error((e as Error).message)
    }
  }, [id])

  const loadApplications = useCallback(async () => {
    if (!id || !user || !team || team.leader.id !== user.id) return
    try {
      setApplications(await get<JoinApplication[]>(`/teams/${id}/applications`))
    } catch {
      /* 非负责人无权限，忽略 */
    }
  }, [id, user, team])

  useEffect(() => {
    load()
  }, [load])

  useEffect(() => {
    loadApplications()
  }, [loadApplications])

  const doRemoveMember = async (memberUserId: number) => {
    try {
      await del(`/teams/${id}/members/${memberUserId}`)
      message.success('已移除成员')
      load()
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  const doLeave = async () => {
    try {
      await post(`/teams/${id}/leave`)
      message.success('已退出团队')
      navigate('/teams')
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  const submitRecruitment = async (v: RecruitmentForm) => {
    try {
      await post(`/teams/${id}/recruitments`, {
        requiredSkills: v.requiredSkills ?? null,
        requiredRole: v.requiredRole ?? null,
        requiredInterests: v.requiredInterests ?? null,
        requiredTimes: v.requiredTimes ?? null,
        headcount: v.headcount,
        note: v.note ?? null,
      })
      message.success('招募信息已发布')
      setRecModalOpen(false)
      form.resetFields()
      load()
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  const closeRecruitment = async (recId: number) => {
    try {
      await post(`/recruitments/${recId}/close`)
      message.success('招募已关闭')
      load()
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  /** AI 解析自然语言招募需求（可选能力，不可用时降级为提示） */
  const doAiParse = async () => {
    if (!aiText.trim()) {
      message.warning('请先输入自然语言招募需求')
      return
    }
    setAiParsing(true)
    try {
      const resp = await post<AiParseResp>('/ai/parse', { text: aiText })
      message.info(resp.message)
      if (resp.enabled) {
        form.setFieldsValue({
          requiredSkills: resp.skills?.join(',') ?? undefined,
          requiredRole: resp.role ?? undefined,
          requiredInterests: resp.interests ?? undefined,
          requiredTimes: resp.times ?? undefined,
          headcount: resp.headcount ?? 1,
        })
      }
    } catch (e) {
      message.error((e as Error).message)
    } finally {
      setAiParsing(false)
    }
  }

  const loadMatch = async () => {
    setLoadingMatch(true)
    try {
      setCandidates(await get<MatchCandidate[]>(`/teams/${id}/match`))
    } catch (e) {
      message.error((e as Error).message)
    } finally {
      setLoadingMatch(false)
    }
  }

  const reviewApplication = async (appId: number, action: string) => {
    try {
      await post(`/applications/${appId}/review`, { action })
      message.success(action === 'approve' ? '已通过申请，该学生已加入团队' : '已拒绝申请')
      load()
      loadApplications()
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  const memberColumns: TableColumnsType<Team['members'][number]> = [
    {
      title: '成员',
      dataIndex: ['user', 'nickname'],
      render: (v, r) => v || r.user.username,
    },
    { title: '团队角色', dataIndex: 'teamRole', width: 120, render: (v) => v || '成员' },
    { title: '加入时间', dataIndex: 'joinedAt', width: 160, render: (v) => fmt(v) },
    {
      title: '操作',
      width: 100,
      render: (_, r) =>
        isLeader ? (
          r.user.id !== team?.leader.id ? (
            <Popconfirm title="确定移除该成员吗？" onConfirm={() => doRemoveMember(r.user.id)}>
              <Button size="small" danger>
                移除
              </Button>
            </Popconfirm>
          ) : null
        ) : r.user.id === user?.id ? (
          <Popconfirm title="确定退出团队吗？" onConfirm={doLeave}>
            <Button size="small" danger>
              退出
            </Button>
          </Popconfirm>
        ) : null,
    },
  ]

  const appColumns: TableColumnsType<JoinApplication> = [
    {
      title: '申请人',
      dataIndex: ['user', 'nickname'],
      render: (v, r) => v || r.user.username,
    },
    {
      title: '档案摘要',
      render: (_, r) => (
        <span>
          {r.user.major || '专业未填'}；技能：
          {(r.user.skills ?? []).map((s) => s.name).join('、') || '未填'}
          {r.user.expectedRole ? `；期望角色：${r.user.expectedRole}` : ''}
        </span>
      ),
    },
    { title: '申请说明', dataIndex: 'message', ellipsis: true, render: (v) => v || '—' },
    { title: '申请时间', dataIndex: 'createdAt', width: 150, render: (v) => fmt(v) },
    {
      title: '操作',
      width: 150,
      render: (_, r) =>
        r.status === 'PENDING' ? (
          <Space>
            <Button size="small" type="primary" onClick={() => reviewApplication(r.id, 'approve')}>
              通过
            </Button>
            <Button size="small" danger onClick={() => reviewApplication(r.id, 'reject')}>
              拒绝
            </Button>
          </Space>
        ) : (
          <Tag>{r.status === 'APPROVED' ? '已通过' : '已拒绝'}</Tag>
        ),
    },
  ]

  const candidateColumns: TableColumnsType<MatchCandidate> = [
    {
      title: '学生',
      dataIndex: 'nickname',
      render: (v, r) => v || r.username,
    },
    { title: '专业', dataIndex: 'major', width: 110, render: (v) => v || '—' },
    { title: '技能', render: (_, r) => r.skills.join('、') || '—' },
    { title: '期望角色', dataIndex: 'expectedRole', width: 100, render: (v) => v || '—' },
    {
      title: '匹配分',
      dataIndex: 'score',
      width: 160,
      sorter: (a, b) => a.score - b.score,
      render: (v: number) => (
        <Space>
          <Progress
            percent={v}
            size="small"
            style={{ width: 80, marginBottom: 0 }}
            showInfo={false}
          />
          <span>{v}</span>
        </Space>
      ),
    },
    {
      title: '等级',
      dataIndex: 'level',
      width: 60,
      render: (v: string) => (
        <Tag color={v === '高' ? 'green' : v === '中' ? 'orange' : 'default'}>{v}</Tag>
      ),
    },
    {
      title: '推荐原因',
      dataIndex: 'reasons',
      render: (v: string[]) => v.map((x) => <Tag key={x}>{x}</Tag>),
    },
  ]

  if (!team) return <Card loading />

  return (
    <div>
      <Card title={`团队：${team.name}`}>
        <Descriptions column={2} bordered size="small">
          <Descriptions.Item label="团队负责人">
            {team.leader.nickname || team.leader.username}
          </Descriptions.Item>
          <Descriptions.Item label="成员数">
            {team.members.length} / {team.maxSize}
          </Descriptions.Item>
          <Descriptions.Item label="关联活动">
            {team.activity ? (
              <Link to={`/activities/${team.activity.id}`}>{team.activity.title}</Link>
            ) : (
              '—'
            )}
          </Descriptions.Item>
          <Descriptions.Item label="创建时间">{fmt(team.createdAt)}</Descriptions.Item>
          <Descriptions.Item label="团队简介" span={2}>
            {team.description || '—'}
          </Descriptions.Item>
        </Descriptions>
      </Card>

      <Card title="团队成员" style={{ marginTop: 16 }}>
        <Table rowKey="id" size="small" columns={memberColumns} dataSource={team.members} pagination={false} />
      </Card>

      {isLeader && (
        <>
          <Card
            title="招募管理"
            style={{ marginTop: 16 }}
            extra={
              <Button type="primary" onClick={() => setRecModalOpen(true)}>
                发布招募
              </Button>
            }
          >
            {recruitments.length === 0 && (
              <Typography.Paragraph type="secondary">
                暂无招募信息。发布招募后，系统可依据技能 / 角色 / 兴趣 / 时间条件为你智能推荐候选人。
              </Typography.Paragraph>
            )}
            <Table
              rowKey="id"
              size="small"
              pagination={false}
              dataSource={recruitments}
              columns={[
                { title: '技能要求', dataIndex: 'requiredSkills', render: (v) => v || '—' },
                { title: '目标角色', dataIndex: 'requiredRole', render: (v) => v || '—' },
                { title: '兴趣方向', dataIndex: 'requiredInterests', render: (v) => v || '—' },
                { title: '需要时间', dataIndex: 'requiredTimes', render: (v) => v || '—' },
                { title: '人数', dataIndex: 'headcount', width: 70, align: 'center' },
                {
                  title: '状态',
                  dataIndex: 'status',
                  width: 90,
                  render: (v: string) =>
                    v === 'OPEN' ? <Tag color="green">开放中</Tag> : <Tag>已关闭</Tag>,
                },
                {
                  title: '操作',
                  width: 90,
                  render: (_, r) =>
                    r.status === 'OPEN' && (
                      <Popconfirm title="关闭该招募？" onConfirm={() => closeRecruitment(r.id)}>
                        <Button size="small">关闭</Button>
                      </Popconfirm>
                    ),
                },
              ]}
            />
          </Card>

          <Card
            title="智能匹配推荐"
            style={{ marginTop: 16 }}
            extra={
              <Button type="primary" loading={loadingMatch} onClick={loadMatch}>
                {candidates ? '重新计算' : '查看匹配推荐'}
              </Button>
            }
          >
            {!candidates && (
              <Typography.Paragraph type="secondary">
                根据团队招募条件与学生个人档案（技能、目标角色、兴趣、可参与时间）规则化计算匹配分，
                展示推荐原因；不依赖 AI 服务。
              </Typography.Paragraph>
            )}
            {candidates && (
              <Table
                rowKey="userId"
                size="small"
                columns={candidateColumns}
                dataSource={candidates}
                pagination={{ pageSize: 6 }}
              />
            )}
          </Card>

          <Card title="加入申请" style={{ marginTop: 16 }}>
            <Table
              rowKey="id"
              size="small"
              columns={appColumns}
              dataSource={applications}
              pagination={{ pageSize: 6 }}
            />
          </Card>
        </>
      )}

      {!isMember && user?.role === 'STUDENT' && (
        <Alert
          style={{ marginTop: 16 }}
          type="info"
          message="你还不是该团队成员"
          description="可在「团队广场」的团队列表中申请加入该团队，等待负责人审核。"
          showIcon
        />
      )}

      <Modal
        title="发布招募需求"
        open={recModalOpen}
        onCancel={() => setRecModalOpen(false)}
        onOk={() => form.submit()}
        width={620}
        destroyOnClose
      >
        <Typography.Paragraph type="secondary" style={{ marginBottom: 8 }}>
          先用一句自然语言描述需求试试 AI 解析（可选，AI 不可用时请直接填写下方表单）
        </Typography.Paragraph>
        <Space.Compact style={{ width: '100%', marginBottom: 16 }}>
          <Input
            placeholder="如：需要一名熟悉 React 的前端开发人员，最好周末有时间"
            value={aiText}
            onChange={(e) => setAiText(e.target.value)}
          />
          <Button loading={aiParsing} onClick={doAiParse}>
            AI 解析
          </Button>
        </Space.Compact>
        <Form form={form} layout="vertical" onFinish={submitRecruitment} initialValues={{ headcount: 1 }}>
          <Space size={12}>
            <Form.Item name="requiredSkills" label="技能要求（逗号分隔）" style={{ width: 320 }}>
              <Input placeholder="如：React,TypeScript" />
            </Form.Item>
            <Form.Item name="requiredRole" label="目标角色">
              <Input placeholder="如：前端开发" style={{ width: 200 }} />
            </Form.Item>
          </Space>
          <Space size={12}>
            <Form.Item name="requiredInterests" label="期望兴趣（逗号分隔）" style={{ width: 320 }}>
              <Input placeholder="如：Web开发,人工智能" />
            </Form.Item>
            <Form.Item name="requiredTimes" label="需要时间（逗号分隔）">
              <Input placeholder="如：周末,工作日晚间" style={{ width: 200 }} />
            </Form.Item>
          </Space>
          <Space size={12}>
            <Form.Item name="headcount" label="招募人数" rules={[{ required: true, message: '请填写人数' }]}>
              <InputNumber min={1} max={10} style={{ width: 120 }} />
            </Form.Item>
            <Form.Item name="note" label="补充说明" style={{ width: 400 }}>
              <Input placeholder="其他要求" />
            </Form.Item>
          </Space>
        </Form>
      </Modal>
    </div>
  )
}
