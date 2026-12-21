import { useCallback, useEffect, useState } from 'react'
import {
  Button,
  Card,
  Col,
  Descriptions,
  Modal,
  Radio,
  Row,
  Select,
  Space,
  Statistic,
  Table,
  Tag,
  message,
} from 'antd'
import type { TableColumnsType } from 'antd'
import { useParams } from 'react-router-dom'
import {
  activityStatusLabel,
  fmt,
  get,
  participationModeLabel,
  post,
  regStatusLabel,
} from '../api'
import type { Activity, Registration, Team } from '../api'
import { useAuth } from '../auth'

interface CheckinTokenResp {
  token: string
  url: string
  qrImage?: string
}

interface StatsResp {
  total: number
  approved: number
  waitlist: number
  pending: number
  checkins: number
  participationRate: number
}

export default function ActivityDetail() {
  const { id } = useParams<{ id: string }>()
  const { user } = useAuth()
  const [activity, setActivity] = useState<Activity | null>(null)
  const [myRegs, setMyRegs] = useState<Registration[]>([])
  const [myTeams, setMyTeams] = useState<Team[]>([])
  const [regType, setRegType] = useState<'INDIVIDUAL' | 'TEAM'>('INDIVIDUAL')
  const [teamId, setTeamId] = useState<number | undefined>()
  const [regs, setRegs] = useState<Registration[]>([])
  const [stats, setStats] = useState<StatsResp | null>(null)
  const [qr, setQr] = useState<CheckinTokenResp | null>(null)

  const load = useCallback(async () => {
    if (!id) return
    try {
      setActivity(await get<Activity>(`/activities/${id}`))
    } catch (e) {
      message.error((e as Error).message)
    }
  }, [id])

  const loadMy = useCallback(async () => {
    try {
      setMyRegs(await get<Registration[]>('/registrations/my'))
      setMyTeams(await get<Team[]>('/teams', { mine: 'true' }))
    } catch {
      /* 未登录时忽略 */
    }
  }, [])

  const loadOrganizer = useCallback(async () => {
    if (!id || !user || !activity || activity.organizer.id !== user.id) return
    try {
      setRegs(await get<Registration[]>(`/activities/${id}/registrations`))
      setStats(await get<StatsResp>(`/activities/${id}/stats`))
    } catch (e) {
      message.error((e as Error).message)
    }
  }, [id, user, activity])

  useEffect(() => {
    load()
    loadMy()
  }, [load, loadMy])

  useEffect(() => {
    loadOrganizer()
  }, [loadOrganizer])

  const isOrganizer = !!user && !!activity && activity.organizer.id === user.id
  const myReg = myRegs.find((r) => r.activity.id === Number(id))
  const teamOptions = myTeams
    .filter((t) => t.activity && t.activity.id === Number(id))
    .filter((t) => t.leader.id === user?.id)
    .map((t) => ({ value: t.id, label: `${t.name}（${t.members.length}/${t.maxSize} 人）` }))

  const doRegister = async () => {
    if (!id) return
    try {
      await post(`/activities/${id}/register`, {
        type: regType,
        teamId: regType === 'TEAM' ? teamId : undefined,
      })
      message.success('报名已提交，等待组织者审核')
      loadMy()
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  const doReview = async (regId: number, action: string) => {
    try {
      await post(`/registrations/${regId}/review`, { action })
      message.success('已处理')
      loadOrganizer()
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  const doPublish = async () => {
    try {
      await post(`/activities/${id}/publish`)
      message.success('活动已发布')
      load()
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  const doCancelActivity = async () => {
    try {
      await post(`/activities/${id}/cancel`)
      message.success('活动已取消')
      load()
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  const genQr = async () => {
    try {
      setQr(await post<CheckinTokenResp>(`/activities/${id}/checkin-token`))
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  const regColumns: TableColumnsType<Registration> = [
    {
      title: '报名人',
      dataIndex: ['user', 'nickname'],
      render: (v, r) => v || r.user.username,
    },
    {
      title: '类型',
      dataIndex: 'regType',
      width: 90,
      render: (v: string, r) =>
        v === 'TEAM' ? <Tag color="geekblue">团队：{r.teamName}</Tag> : <Tag>个人</Tag>,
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
      width: 220,
      render: (_, r) =>
        ['PENDING', 'WAITLIST'].includes(r.status) ? (
          <Space>
            <Button size="small" type="primary" onClick={() => doReview(r.id, 'approve')}>
              通过
            </Button>
            <Button size="small" onClick={() => doReview(r.id, 'waitlist')}>
              候补
            </Button>
            <Button size="small" danger onClick={() => doReview(r.id, 'reject')}>
              拒绝
            </Button>
          </Space>
        ) : (
          '—'
        ),
    },
  ]

  if (!activity) return <Card loading />

  const canIndividual = ['INDIVIDUAL', 'EITHER'].includes(activity.participationMode)
  const canTeam = ['TEAM', 'EITHER'].includes(activity.participationMode)

  return (
    <div>
      <Card
        title={activity.title}
        extra={
          <Tag color={activityStatusLabel[activity.status]?.color}>
            {activityStatusLabel[activity.status]?.label}
          </Tag>
        }
      >
        <Descriptions column={2} bordered size="small">
          <Descriptions.Item label="活动类型">{activity.type}</Descriptions.Item>
          <Descriptions.Item label="参与方式">
            {participationModeLabel[activity.participationMode]}
          </Descriptions.Item>
          <Descriptions.Item label="活动时间">
            {fmt(activity.startTime)} ~ {fmt(activity.endTime)}
          </Descriptions.Item>
          <Descriptions.Item label="地点">{activity.location || '—'}</Descriptions.Item>
          <Descriptions.Item label="报名时间">
            {fmt(activity.regStartTime)} ~ {fmt(activity.regDeadline)}
          </Descriptions.Item>
          <Descriptions.Item label="人数上限">{activity.maxParticipants}</Descriptions.Item>
          <Descriptions.Item label="组织者">
            {activity.organizer.nickname || activity.organizer.username}
          </Descriptions.Item>
          {canTeam && (
            <Descriptions.Item label="团队人数要求">
              {activity.teamMinSize ?? '—'} ~ {activity.teamMaxSize ?? '—'} 人
            </Descriptions.Item>
          )}
          <Descriptions.Item label="活动简介" span={2}>
            {activity.description || '—'}
          </Descriptions.Item>
        </Descriptions>
      </Card>

      {/* 学生报名区 */}
      {user && !isOrganizer && activity.status === 'PUBLISHED' && (
        <Card title="活动报名" style={{ marginTop: 16 }}>
          {myReg ? (
            <Space>
              <span>我的报名状态：</span>
              <Tag color={regStatusLabel[myReg.status]?.color}>
                {regStatusLabel[myReg.status]?.label}
              </Tag>
              {myReg.teamName && <span>团队：{myReg.teamName}</span>}
            </Space>
          ) : (
            <Space direction="vertical" style={{ width: '100%' }}>
              {canIndividual && canTeam && (
                <Radio.Group
                  value={regType}
                  onChange={(e) => setRegType(e.target.value as 'INDIVIDUAL' | 'TEAM')}
                >
                  <Radio.Button value="INDIVIDUAL">个人报名</Radio.Button>
                  <Radio.Button value="TEAM" disabled={teamOptions.length === 0}>
                    团队报名
                  </Radio.Button>
                </Radio.Group>
              )}
              {canTeam && regType === 'TEAM' && teamOptions.length > 0 && (
                <Select
                  placeholder="选择你负责的、关联本活动的团队"
                  style={{ width: 320 }}
                  options={teamOptions}
                  value={teamId}
                  onChange={setTeamId}
                />
              )}
              <div>
                <Button
                  type="primary"
                  onClick={doRegister}
                  disabled={regType === 'TEAM' && !teamId}
                >
                  {canIndividual && canTeam
                    ? regType === 'TEAM'
                      ? '提交团队报名'
                      : '提交个人报名'
                    : canTeam
                      ? '提交团队报名'
                      : '提交个人报名'}
                </Button>
                {canTeam && regType === 'TEAM' && teamOptions.length === 0 && (
                  <span style={{ marginLeft: 12, color: '#999' }}>
                    你还不是任何关联本活动团队的负责人，请先到「团队广场」创建团队
                  </span>
                )}
              </div>
            </Space>
          )}
        </Card>
      )}

      {/* 组织者管理区 */}
      {isOrganizer && (
        <Card title="组织者管理" style={{ marginTop: 16 }}>
          <Space wrap style={{ marginBottom: 16 }}>
            {activity.status === 'DRAFT' && (
              <Button type="primary" onClick={doPublish}>
                发布活动
              </Button>
            )}
            {activity.status === 'PUBLISHED' && (
              <Button danger onClick={doCancelActivity}>
                取消活动
              </Button>
            )}
            {activity.status === 'PUBLISHED' && (
              <Button onClick={genQr}>生成签到二维码</Button>
            )}
          </Space>

          {stats && (
            <Row gutter={16} style={{ marginBottom: 16 }}>
              <Col span={4}>
                <Statistic title="报名总数" value={stats.total} />
              </Col>
              <Col span={4}>
                <Statistic title="已通过" value={stats.approved} />
              </Col>
              <Col span={4}>
                <Statistic title="待审核" value={stats.pending} />
              </Col>
              <Col span={4}>
                <Statistic title="候补中" value={stats.waitlist} />
              </Col>
              <Col span={4}>
                <Statistic title="签到人数" value={stats.checkins} />
              </Col>
              <Col span={4}>
                <Statistic title="参与率" value={stats.participationRate} suffix="%" />
              </Col>
            </Row>
          )}

          <Table
            rowKey="id"
            size="small"
            columns={regColumns}
            dataSource={regs}
            pagination={{ pageSize: 6 }}
          />
        </Card>
      )}

      <Modal
        title="活动签到二维码"
        open={!!qr}
        onCancel={() => setQr(null)}
        footer={null}
        centered
      >
        {qr && (
          <div style={{ textAlign: 'center' }}>
            <img src={qr.qrImage} alt="签到二维码" style={{ width: 280 }} />
            <p style={{ wordBreak: 'break-all', color: '#666', fontSize: 12 }}>{qr.url}</p>
            <p style={{ color: '#999' }}>
              学生扫码后进入签到页，服务端将验证活动状态与报名资格，并拦截重复签到
            </p>
          </div>
        )}
      </Modal>
    </div>
  )
}
