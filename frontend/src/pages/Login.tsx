import { useState } from 'react'
import { Button, Card, Form, Input, message, Space, Typography } from 'antd'
import { Link, useNavigate } from 'react-router-dom'
import { post } from '../api'
import type { User } from '../api'
import { useAuth } from '../auth'

interface LoginForm {
  username: string
  password: string
}

interface LoginResp {
  token: string
  user: User
}

export default function Login() {
  const [loading, setLoading] = useState(false)
  const navigate = useNavigate()
  const { login } = useAuth()

  const doLogin = async (username: string, password: string) => {
    setLoading(true)
    try {
      const resp = await post<LoginResp>('/auth/login', { username, password })
      login(resp.token, resp.user)
      message.success(`欢迎回来，${resp.user.nickname || resp.user.username}`)
      // 扫码签到场景：登录后跳回签到页
      const pending = localStorage.getItem('pendingCheckinToken')
      navigate(pending ? '/checkin' : '/')
    } catch (e) {
      message.error((e as Error).message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="auth-page">
      <Card className="auth-card" bordered={false}>
        <button className="brand auth-brand" type="button">
          <span className="brand-mark">U</span><span>UniLink</span>
        </button>
        <Typography.Title level={2}>欢迎回来</Typography.Title>
        <Typography.Paragraph type="secondary">
          登录 UniLink，发现校园活动并组建你的团队。
        </Typography.Paragraph>
        <Form<LoginForm> layout="vertical" onFinish={(v) => doLogin(v.username, v.password)}>
          <Form.Item name="username" label="用户名" rules={[{ required: true, message: '请输入用户名' }]}>
            <Input placeholder="用户名" />
          </Form.Item>
          <Form.Item name="password" label="密码" rules={[{ required: true, message: '请输入密码' }]}>
            <Input.Password placeholder="密码" />
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={loading}>
            登录
          </Button>
        </Form>
        <div style={{ marginTop: 12, textAlign: 'center' }}>
          还没有账号？<Link to="/register">立即注册</Link>
        </div>
        <Typography.Paragraph type="secondary" style={{ marginTop: 16, fontSize: 12 }}>
          测试账号（模拟数据，密码均为 123456）：admin（管理员）、org1（组织者）、stu1~stu6（学生）
        </Typography.Paragraph>
        <Space wrap style={{ justifyContent: 'center', display: 'flex' }}>
          {(['admin', 'org1', 'stu1', 'stu2', 'stu3', 'stu4'] as const).map((u) => (
            <Button key={u} size="small" onClick={() => doLogin(u, '123456')}>
              {u}
            </Button>
          ))}
        </Space>
      </Card>
    </div>
  )
}
