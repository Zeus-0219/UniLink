import { useEffect, useState } from 'react'
import { Button, Card, Form, Input, InputNumber, Select, message } from 'antd'
import { useNavigate } from 'react-router-dom'
import { get, post } from '../api'
import type { Activity, Team } from '../api'

interface TeamForm {
  name: string
  description?: string
  activityId?: number
  maxSize: number
}

export default function TeamCreate() {
  const navigate = useNavigate()
  const [activities, setActivities] = useState<Activity[]>([])
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    get<Activity[]>('/activities', { status: 'PUBLISHED' })
      .then((list) => setActivities(list.filter((a) => ['TEAM', 'EITHER'].includes(a.participationMode))))
      .catch((e) => message.error((e as Error).message))
  }, [])

  const onFinish = async (v: TeamForm) => {
    setLoading(true)
    try {
      const team = await post<Team>('/teams', {
        name: v.name,
        description: v.description ?? null,
        activityId: v.activityId ?? null,
        maxSize: v.maxSize,
      })
      message.success('团队创建成功，你已成为团队负责人')
      navigate(`/teams/${team.id}`)
    } catch (e) {
      message.error((e as Error).message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <Card title="创建团队" style={{ maxWidth: 640 }}>
      <Form<TeamForm>
        layout="vertical"
        onFinish={onFinish}
        initialValues={{ maxSize: 5 }}
      >
        <Form.Item name="name" label="团队名称" rules={[{ required: true, message: '请输入团队名称' }]}>
          <Input placeholder="如：代码星球队" />
        </Form.Item>
        <Form.Item name="activityId" label="关联活动（团队报名需关联对应活动）">
          <Select
            allowClear
            placeholder="选择活动"
            options={activities.map((a) => ({ value: a.id, label: `${a.title}（${a.type}）` }))}
          />
        </Form.Item>
        <Form.Item name="description" label="团队简介">
          <Input.TextArea rows={3} placeholder="团队方向、目标等" />
        </Form.Item>
        <Form.Item name="maxSize" label="人数上限" rules={[{ required: true, message: '请输入人数上限' }]}>
          <InputNumber min={2} max={20} style={{ width: 140 }} />
        </Form.Item>
        <Button type="primary" htmlType="submit" loading={loading}>
          创建团队
        </Button>
      </Form>
    </Card>
  )
}
