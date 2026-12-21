import { useEffect, useState } from 'react'
import { Button, Card, Col, Form, Input, Row, Select, Typography, message } from 'antd'
import { put } from '../api'
import type { User } from '../api'
import { useAuth } from '../auth'

interface ProfileForm {
  nickname?: string
  major?: string
  interests?: string
  expectedRole?: string
  availableTimes?: string
  skills?: { name: string; level: number }[]
}

const EXPECTED_ROLES = ['前端开发', '后端开发', '全栈开发', 'UI设计', '产品经理', '数据分析', '项目管理', '测试']

export default function Profile() {
  const { user, refresh } = useAuth()
  const [form] = Form.useForm<ProfileForm>()
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    if (!user) return
    form.setFieldsValue({
      nickname: user.nickname ?? undefined,
      major: user.major ?? undefined,
      interests: user.interests ?? undefined,
      expectedRole: user.expectedRole ?? undefined,
      availableTimes: user.availableTimes ?? undefined,
      skills: user.skills ?? [],
    })
  }, [user, form])

  const onFinish = async (v: ProfileForm) => {
    setLoading(true)
    try {
      await put('/users/me', {
        nickname: v.nickname ?? null,
        major: v.major ?? null,
        interests: v.interests ?? null,
        expectedRole: v.expectedRole ?? null,
        availableTimes: v.availableTimes ?? null,
        skills: v.skills ?? [],
      })
      message.success('档案已保存')
      await refresh()
    } catch (e) {
      message.error((e as Error).message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <Card title={<span className="profile-card-title">个人档案</span>} className="profile-card" style={{ maxWidth: 760 }}>
      <Typography.Paragraph type="secondary">
        技能、目标角色、兴趣与可参与时间是「智能匹配」的数据基础，完善档案可获得更准确的推荐。
      </Typography.Paragraph>
      <Form form={form} layout="vertical" onFinish={onFinish}>
        <Row gutter={16}>
          <Col span={12}>
            <Form.Item name="nickname" label="昵称">
              <Input placeholder="昵称" />
            </Form.Item>
          </Col>
          <Col span={12}>
            <Form.Item name="major" label="专业">
              <Input placeholder="如：软件工程" />
            </Form.Item>
          </Col>
        </Row>
        <Row gutter={16}>
          <Col span={12}>
            <Form.Item name="expectedRole" label="期望团队角色">
              <Select
                allowClear
                placeholder="选择或留空"
                options={EXPECTED_ROLES.map((r) => ({ value: r, label: r }))}
              />
            </Form.Item>
          </Col>
          <Col span={12}>
            <Form.Item name="availableTimes" label="可参与时间（逗号分隔）">
              <Input placeholder="如：周末,工作日晚间" />
            </Form.Item>
          </Col>
        </Row>
        <Form.Item name="interests" label="兴趣方向（逗号分隔）">
          <Input placeholder="如：Web开发,人工智能,创业实践" />
        </Form.Item>
        <Form.Item label="技能列表（熟练程度 1~5）">
          <Form.List name="skills">
            {(fields, { add, remove }) => (
              <>
                {fields.map((field) => (
                  <Row key={field.key} gutter={8} style={{ marginBottom: 8 }}>
                    <Col span={8}>
                      <Form.Item
                        name={[field.name, 'name']}
                        noStyle
                        rules={[{ required: true, message: '技能名不能为空' }]}
                      >
                        <Input placeholder="技能名，如 React" />
                      </Form.Item>
                    </Col>
                    <Col span={8}>
                      <Form.Item name={[field.name, 'level']} noStyle initialValue={3}>
                        <Select
                          options={[1, 2, 3, 4, 5].map((n) => ({
                            value: n,
                            label: `${'★'.repeat(n)}（${n}）`,
                          }))}
                        />
                      </Form.Item>
                    </Col>
                    <Col span={4}>
                      <Button
                        className="profile-delete-button"
                        onClick={() => remove(field.name)}
                      >
                        删除
                      </Button>
                    </Col>
                  </Row>
                ))}
                <Button
                  type="dashed"
                  className="profile-add-button"
                  onClick={() => add({ name: '', level: 3 })}
                  block
                >
                  添加技能
                </Button>
              </>
            )}
          </Form.List>
        </Form.Item>
        <Button
          type="primary"
          className="profile-save-button"
          htmlType="submit"
          loading={loading}
        >
          保存档案
        </Button>
      </Form>
    </Card>
  )
}
