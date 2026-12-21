import { useCallback, useEffect, useState } from 'react'
import {
  Button,
  Card,
  DatePicker,
  Form,
  Input,
  InputNumber,
  Modal,
  Radio,
  Select,
  Space,
  Table,
  Tabs,
  Tag,
  message,
} from 'antd'
import type { TableColumnsType } from 'antd'
import { Link } from 'react-router-dom'
import {
  CalendarOutlined,
  EnvironmentOutlined,
  TeamOutlined,
  ThunderboltOutlined,
} from '@ant-design/icons'
import type { Dayjs } from 'dayjs'
import dayjs from 'dayjs'
import { activityStatusLabel, fmt, get, participationModeLabel, post, put } from '../api'
import type { Activity } from '../api'
import { useAuth } from '../auth'

interface ActivityForm {
  title: string
  type: string
  description?: string
  location?: string
  startTime?: Dayjs
  endTime?: Dayjs
  regStartTime?: Dayjs
  regDeadline?: Dayjs
  maxParticipants: number
  participationMode: string
  teamMinSize?: number
  teamMaxSize?: number
}

interface ActivityDescriptionResp {
  description: string
}

const ACTIVITY_TYPES = ['竞赛', '实践', '讲座', '其他']

export default function ActivityList() {
  const { user } = useAuth()
  const [activities, setActivities] = useState<Activity[]>([])
  const [myActivities, setMyActivities] = useState<Activity[]>([])
  const [loading, setLoading] = useState(false)
  const [keyword, setKeyword] = useState('')
  const [type, setType] = useState<string | undefined>()
  const [status, setStatus] = useState<string | undefined>()
  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState<Activity | null>(null)
  const [generatingDescription, setGeneratingDescription] = useState(false)
  const [form] = Form.useForm<ActivityForm>()

  const isOrganizer = user?.role === 'ORGANIZER' || user?.role === 'ADMIN'

  const loadPublic = useCallback(async () => {
    setLoading(true)
    try {
      const list = await get<Activity[]>('/activities', { keyword, type, status })
      setActivities(list)
    } catch (e) {
      message.error((e as Error).message)
    } finally {
      setLoading(false)
    }
  }, [keyword, type, status])

  const loadMy = useCallback(async () => {
    if (!isOrganizer) return
    try {
      setMyActivities(await get<Activity[]>('/activities/my'))
    } catch (e) {
      message.error((e as Error).message)
    }
  }, [isOrganizer])

  useEffect(() => {
    loadPublic()
  }, [loadPublic])

  useEffect(() => {
    loadMy()
  }, [loadMy])

  const openCreate = () => {
    setEditing(null)
    form.resetFields()
    form.setFieldsValue({ participationMode: 'INDIVIDUAL', maxParticipants: 50 })
    setModalOpen(true)
  }

  const openEdit = (a: Activity) => {
    setEditing(a)
    form.setFieldsValue({
      title: a.title,
      type: a.type,
      description: a.description ?? undefined,
      location: a.location ?? undefined,
      startTime: a.startTime ? dayjs(a.startTime) : undefined,
      endTime: a.endTime ? dayjs(a.endTime) : undefined,
      regStartTime: a.regStartTime ? dayjs(a.regStartTime) : undefined,
      regDeadline: a.regDeadline ? dayjs(a.regDeadline) : undefined,
      maxParticipants: a.maxParticipants,
      participationMode: a.participationMode,
      teamMinSize: a.teamMinSize ?? undefined,
      teamMaxSize: a.teamMaxSize ?? undefined,
    })
    setModalOpen(true)
  }

  const submit = async (v: ActivityForm) => {
    const payload = {
      title: v.title,
      type: v.type,
      description: v.description ?? null,
      location: v.location ?? null,
      startTime: v.startTime ? v.startTime.format('YYYY-MM-DDTHH:mm:ss') : null,
      endTime: v.endTime ? v.endTime.format('YYYY-MM-DDTHH:mm:ss') : null,
      regStartTime: v.regStartTime ? v.regStartTime.format('YYYY-MM-DDTHH:mm:ss') : null,
      regDeadline: v.regDeadline ? v.regDeadline.format('YYYY-MM-DDTHH:mm:ss') : null,
      maxParticipants: v.maxParticipants,
      participationMode: v.participationMode,
      teamMinSize: v.teamMinSize ?? null,
      teamMaxSize: v.teamMaxSize ?? null,
    }
    try {
      if (editing) {
        await put(`/activities/${editing.id}`, payload)
        message.success('活动已更新')
      } else {
        await post('/activities', payload)
        message.success('活动已创建（草稿），发布后对学生可见')
      }
      setModalOpen(false)
      loadMy()
      loadPublic()
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  const generateDescription = async () => {
    const values = form.getFieldsValue()
    if (!values.title?.trim() || !values.type) {
      message.warning('请先填写活动名称和活动类型')
      return
    }

    setGeneratingDescription(true)
    try {
      const result = await post<ActivityDescriptionResp>('/ai/activity-description', {
        title: values.title,
        type: values.type,
        location: values.location,
        startTime: values.startTime?.format('YYYY-MM-DDTHH:mm:ss'),
        endTime: values.endTime?.format('YYYY-MM-DDTHH:mm:ss'),
        participationMode: values.participationMode,
        maxParticipants: values.maxParticipants,
        teamMinSize: values.teamMinSize,
        teamMaxSize: values.teamMaxSize,
        description: values.description,
      })
      form.setFieldValue('description', result.description)
      message.success('简介已生成，可编辑后再保存')
    } catch (e) {
      message.error((e as Error).message)
    } finally {
      setGeneratingDescription(false)
    }
  }

  const doPublish = async (a: Activity) => {
    try {
      await post(`/activities/${a.id}/publish`)
      message.success('活动已发布')
      loadMy()
      loadPublic()
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  const doCancel = async (a: Activity) => {
    try {
      await post(`/activities/${a.id}/cancel`)
      message.success('活动已取消')
      loadMy()
      loadPublic()
    } catch (e) {
      message.error((e as Error).message)
    }
  }

  const publicColumns: TableColumnsType<Activity> = [
    {
      title: '活动名称',
      dataIndex: 'title',
      render: (t: string, r) => <Link to={`/activities/${r.id}`}>{t}</Link>,
    },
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
    { title: '活动时间', dataIndex: 'startTime', width: 160, render: (v) => fmt(v) },
    { title: '报名截止', dataIndex: 'regDeadline', width: 160, render: (v) => fmt(v) },
    { title: '地点', dataIndex: 'location', ellipsis: true },
    { title: '人数上限', dataIndex: 'maxParticipants', width: 90, align: 'center' },
    {
      title: '参与方式',
      dataIndex: 'participationMode',
      width: 130,
      render: (m: string) => participationModeLabel[m],
    },
    {
      title: '组织者',
      dataIndex: ['organizer', 'nickname'],
      width: 150,
      render: (v, r) => v || r.organizer.username,
    },
  ]

  const myColumns: TableColumnsType<Activity> = [
    ...publicColumns,
    {
      title: '操作',
      width: 200,
      render: (_, r) => (
        <Space>
          {r.status === 'DRAFT' && (
            <Button size="small" type="primary" onClick={() => doPublish(r)}>
              发布
            </Button>
          )}
          {r.status === 'PUBLISHED' && (
            <Button size="small" danger onClick={() => doCancel(r)}>
              取消
            </Button>
          )}
          <Button size="small" onClick={() => openEdit(r)}>
            编辑
          </Button>
          <Button size="small" type="link">
            <Link to={`/activities/${r.id}`}>管理</Link>
          </Button>
        </Space>
      ),
    },
  ]

  return (
    <div>
      <section className="page-hero">
        <div>
          <span className="eyebrow">校园发现 · Campus</span>
          <h1>发现并参与更精彩的<br /><em>校园活动。</em></h1>
          <p>浏览近期活动、找到志同道合的伙伴，一起把想法变成现实。</p>
        </div>
        <div className="hero-feature">
          <span className="hero-feature-tag">即将开始</span>
          <h3>{activities[0]?.title || '发现校园精彩活动'}</h3>
          <p><CalendarOutlined /> {activities[0] ? fmt(activities[0].startTime) : '期待你的参与'}</p>
          <p><EnvironmentOutlined /> {activities[0]?.location || '校园各地'}</p>
          <Link to={activities[0] ? `/activities/${activities[0].id}` : '/teams'} className="hero-link">
            查看详情
          </Link>
        </div>
      </section>

      <Card className="search-card">
        <Space wrap style={{ marginBottom: 16 }}>
          <Input.Search
            placeholder="按活动名称搜索"
            allowClear
            style={{ width: 240 }}
            onSearch={setKeyword}
          />
          <Select
            placeholder="活动类型"
            allowClear
            style={{ width: 120 }}
            options={ACTIVITY_TYPES.map((t) => ({ value: t, label: t }))}
            onChange={setType}
          />
          <Select
            placeholder="活动状态"
            allowClear
            style={{ width: 120 }}
            options={[
              { value: 'PUBLISHED', label: '报名中' },
              { value: 'CANCELLED', label: '已取消' },
            ]}
            onChange={setStatus}
          />
          {isOrganizer && (
            <Button type="primary" onClick={openCreate}>
              创建活动
            </Button>
          )}
        </Space>
        <Tabs
          items={[
            {
              key: 'public',
              label: '活动广场',
              children: (
                <div className="activity-grid">
                  {activities.map((activity) => (
                    <Link className="activity-card" to={`/activities/${activity.id}`} key={activity.id}>
                      <div className="activity-card-top">
                        <Tag>{activity.type}</Tag>
                        <Tag color={activity.status === 'PUBLISHED' ? 'success' : 'default'}>
                          {activityStatusLabel[activity.status]?.label || activity.status}
                        </Tag>
                      </div>
                      <h3>{activity.title}</h3>
                      <p className="activity-desc">{activity.description || '一起参与校园活动，认识更多伙伴。'}</p>
                      <div className="activity-meta">
                        <span><CalendarOutlined /> {fmt(activity.startTime)}</span>
                        <span><EnvironmentOutlined /> {activity.location || '地点待定'}</span>
                      </div>
                      <div className="activity-card-bottom">
                        <span><TeamOutlined /> 限 {activity.maxParticipants} 人</span>
                        <span className="card-arrow">查看详情 →</span>
                      </div>
                    </Link>
                  ))}
                  {!loading && activities.length === 0 && (
                    <div className="empty-state">暂无符合条件的活动</div>
                  )}
                </div>
              ),
            },
            ...(isOrganizer
              ? [
                  {
                    key: 'mine',
                    label: '我发布的活动',
                    children: (
                      <Table
                        rowKey="id"
                        columns={myColumns}
                        dataSource={myActivities}
                        pagination={{ pageSize: 8 }}
                      />
                    ),
                  },
                ]
              : []),
          ]}
        />
      </Card>

      <Modal
        title={editing ? '编辑活动' : '创建活动'}
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        onOk={() => form.submit()}
        width={640}
        destroyOnClose
      >
        <Form form={form} layout="vertical" onFinish={submit}>
          <Form.Item name="title" label="活动名称" rules={[{ required: true, message: '请输入活动名称' }]}>
            <Input placeholder="如：校园 Web 创新应用挑战赛" />
          </Form.Item>
          <Space size={12}>
            <Form.Item name="type" label="活动类型" rules={[{ required: true, message: '请选择类型' }]}>
              <Select style={{ width: 140 }} options={ACTIVITY_TYPES.map((t) => ({ value: t, label: t }))} />
            </Form.Item>
            <Form.Item name="location" label="地点">
              <Input style={{ width: 300 }} placeholder="活动地点" />
            </Form.Item>
          </Space>
          <Form.Item
            name="description"
            label={
              <div className="activity-description-label">
                <span>活动简介</span>
                <Button
                  type="link"
                  size="small"
                  icon={<ThunderboltOutlined />}
                  loading={generatingDescription}
                  onClick={generateDescription}
                >
                  AI 生成 / 润色
                </Button>
              </div>
            }
          >
            <Input.TextArea rows={3} placeholder="活动介绍" />
          </Form.Item>
          <Space size={12}>
            <Form.Item name="startTime" label="活动开始时间">
              <DatePicker showTime style={{ width: 200 }} />
            </Form.Item>
            <Form.Item name="endTime" label="活动结束时间">
              <DatePicker showTime style={{ width: 200 }} />
            </Form.Item>
          </Space>
          <Space size={12}>
            <Form.Item name="regStartTime" label="报名开始时间">
              <DatePicker showTime style={{ width: 200 }} />
            </Form.Item>
            <Form.Item name="regDeadline" label="报名截止时间">
              <DatePicker showTime style={{ width: 200 }} />
            </Form.Item>
          </Space>
          <Space size={12}>
            <Form.Item
              name="maxParticipants"
              label="人数上限"
              rules={[{ required: true, message: '请输入人数上限' }]}
            >
              <InputNumber min={1} style={{ width: 120 }} />
            </Form.Item>
            <Form.Item
              name="participationMode"
              label="参与方式"
              rules={[{ required: true, message: '请选择参与方式' }]}
            >
              <Radio.Group>
                <Radio value="INDIVIDUAL">个人</Radio>
                <Radio value="TEAM">团队</Radio>
                <Radio value="EITHER">均可</Radio>
              </Radio.Group>
            </Form.Item>
          </Space>
          <Form.Item noStyle shouldUpdate={(a, b) => a.participationMode !== b.participationMode}>
            {({ getFieldValue }) =>
              ['TEAM', 'EITHER'].includes(getFieldValue('participationMode')) ? (
                <Space size={12}>
                  <Form.Item name="teamMinSize" label="团队人数下限">
                    <InputNumber min={1} style={{ width: 120 }} />
                  </Form.Item>
                  <Form.Item name="teamMaxSize" label="团队人数上限">
                    <InputNumber min={1} style={{ width: 120 }} />
                  </Form.Item>
                </Space>
              ) : null
            }
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}
