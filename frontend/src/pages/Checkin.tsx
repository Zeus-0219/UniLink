import { useEffect, useState } from 'react'
import { Button, Card, Result, Spin, Typography } from 'antd'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { get, post } from '../api'
import type { CheckinRecord } from '../api'
import { useAuth } from '../auth'

export default function Checkin() {
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const { user } = useAuth()
  const [record, setRecord] = useState<CheckinRecord | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  const token = params.get('token') || localStorage.getItem('pendingCheckinToken') || ''

  useEffect(() => {
    if (!user || !token) return
    setLoading(true)
    post<CheckinRecord>('/checkin', { token })
      .then((r) => {
        setRecord(r)
        localStorage.removeItem('pendingCheckinToken')
      })
      .catch((e) => setError((e as Error).message))
      .finally(() => setLoading(false))
  }, [user, token])

  // 未登录：暂存签到 token，引导登录后自动回来
  useEffect(() => {
    if (!user && token) {
      localStorage.setItem('pendingCheckinToken', token)
    }
  }, [user, token])

  if (loading && user && token) {
    return (
      <div style={{ minHeight: '100vh', display: 'flex', justifyContent: 'center', alignItems: 'center' }}>
        <Spin tip="正在验证签到资格..." />
      </div>
    )
  }

  if (!user) {
    return (
      <div style={{ minHeight: '100vh', display: 'flex', justifyContent: 'center', alignItems: 'center', background: '#f0f2f5' }}>
        <Card style={{ width: 420, textAlign: 'center' }}>
          <Typography.Title level={4}>活动签到</Typography.Title>
          <Typography.Paragraph type="secondary">
            请先登录，登录后将自动继续完成签到
          </Typography.Paragraph>
          <Button type="primary" onClick={() => navigate('/login')}>
            去登录
          </Button>
        </Card>
      </div>
    )
  }

  if (record) {
    return (
      <div style={{ minHeight: '100vh', display: 'flex', justifyContent: 'center', alignItems: 'center', background: '#f0f2f5' }}>
        <Card style={{ width: 460 }}>
          <Result
            status="success"
            title="签到成功"
            subTitle={`活动：${record.activity.title}`}
            extra={<Link to="/activities">返回活动广场</Link>}
          />
        </Card>
      </div>
    )
  }

  return (
    <div style={{ minHeight: '100vh', display: 'flex', justifyContent: 'center', alignItems: 'center', background: '#f0f2f5' }}>
      <Card style={{ width: 460 }}>
        <Result
          status="warning"
          title="签到未成功"
          subTitle={error || '缺少有效的签到凭证，请从活动签到二维码扫码进入'}
          extra={<Link to="/activities">返回活动广场</Link>}
        />
      </Card>
    </div>
  )
}
