import { useState } from 'react'
import { Button, Card, Form, Input, message, Radio, Typography } from 'antd'
import { Link, useNavigate } from 'react-router-dom'
import { post } from '../api'
import type { User } from '../api'
import { useAuth } from '../auth'

interface RegisterForm {
  username: string
  password: string
  confirm: string
  nickname?: string
  role: string
}

interface LoginResp {
  token: string
  user: User
}

export default function Register() {
  const [loading, setLoading] = useState(false)
  const navigate = useNavigate()
  const { login } = useAuth()

  const onFinish = async (v: RegisterForm) => {
    setLoading(true)
    try {
      await post('/auth/register', {
        username: v.username,
        password: v.password,
        nickname: v.nickname,
        role: v.role,
      })
      message.success('注册成功，已自动登录')
      // 注册成功后自动登录
      const resp = await post<LoginResp>('/auth/login', {
        username: v.username,
        password: v.password,
      })
      login(resp.token, resp.user)
      navigate('/profile')
    } catch (e) {
      message.error((e as Error).message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <div
      style={{
        minHeight: '100vh',
        display: 'flex',
        justifyContent: 'center',
        alignItems: 'center',
        background: '#f0f2f5',
      }}
    >
        <Card style={{ width: 420 }}>
          <Typography.Title level={3} style={{ textAlign: 'center' }}>
            注册 UniLink 账号
          </Typography.Title>
          <Form<RegisterForm>
            layout="vertical"
            initialValues={{ role: 'STUDENT' }}
            onFinish={onFinish}
          >
            <Form.Item
              name="username"
              label="用户名"
              rules={[{ required: true, message: '请输入用户名' }]}
            >
              <Input placeholder="登录账号" />
            </Form.Item>
            <Form.Item
              name="password"
              label="密码"
              rules={[
                { required: true, message: '请输入密码' },
                { min: 6, message: '密码至少 6 位' },
              ]}
            >
              <Input.Password placeholder="密码" />
            </Form.Item>
            <Form.Item
              name="confirm"
              label="确认密码"
              dependencies={['password']}
              rules={[
                { required: true, message: '请再次输入密码' },
                ({ getFieldValue }) => ({
                  validator(_, value) {
                    if (!value || getFieldValue('password') === value) return Promise.resolve()
                    return Promise.reject(new Error('两次输入的密码不一致'))
                  },
                }),
              ]}
            >
              <Input.Password placeholder="确认密码" />
            </Form.Item>
            <Form.Item name="nickname" label="昵称">
              <Input placeholder="昵称（选填）" />
            </Form.Item>
            <Form.Item name="role" label="注册身份">
              <Radio.Group>
                <Radio value="STUDENT">学生</Radio>
                <Radio value="ORGANIZER">活动组织者</Radio>
              </Radio.Group>
            </Form.Item>
            <Button type="primary" htmlType="submit" block loading={loading}>
              注册
            </Button>
          </Form>
          <div style={{ marginTop: 12, textAlign: 'center' }}>
            已有账号？<Link to="/login">去登录</Link>
          </div>
        </Card>
    </div>
  )
}
