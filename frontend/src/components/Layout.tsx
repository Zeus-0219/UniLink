import { Layout as AntLayout, Menu, Tag, Button, Space, Typography, Avatar } from 'antd'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import {
  CalendarOutlined,
  FileDoneOutlined,
  TeamOutlined,
  SolutionOutlined,
  UserOutlined,
  PlusOutlined,
  DashboardOutlined,
  LogoutOutlined,
} from '@ant-design/icons'
import { useAuth } from '../auth'
import { roleLabel } from '../api'

const { Header, Sider, Content } = AntLayout
const { Title } = Typography

export default function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()

  const items = [
    { key: '/activities', icon: <CalendarOutlined />, label: '活动广场' },
    { key: '/my/registrations', icon: <FileDoneOutlined />, label: '我的报名' },
    { key: '/teams', icon: <TeamOutlined />, label: '团队广场' },
    { key: '/my/applications', icon: <SolutionOutlined />, label: '我的申请' },
    { key: '/profile', icon: <UserOutlined />, label: '个人档案' },
  ]
  if (user?.role === 'STUDENT') {
    items.push({ key: '/teams/create', icon: <PlusOutlined />, label: '创建团队' })
  }
  if (user?.role === 'ADMIN') {
    items.push({ key: '/admin', icon: <DashboardOutlined />, label: '后台管理' })
  }

  return (
    <AntLayout style={{ minHeight: '100vh' }}>
      <Sider theme="light" width={220} className="app-sider">
        <button className="brand" onClick={() => navigate('/activities')}>
          <span className="brand-mark">U</span>
          <span>UniLink</span>
        </button>
        <Menu
          className="app-menu"
          theme="light"
          mode="inline"
          selectedKeys={[location.pathname]}
          items={items}
          onClick={({ key }) => navigate(key)}
        />
      </Sider>
      <AntLayout>
        <Header
          style={{
            background: '#fff',
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            height: 72,
            paddingInline: 32,
            borderBottom: '1px solid #f0f0f0',
          }}
          className="app-header"
        >
          <Title level={4} style={{ margin: 0 }}>
            <span className="header-subtitle">校园活动与团队协作平台</span>
          </Title>
          <Space size={12}>
            <Avatar className="user-avatar">{(user?.nickname || user?.username || 'U').slice(0, 1)}</Avatar>
            <span className="user-name">{user?.nickname || user?.username}</span>
            <Tag color={user?.role === 'ADMIN' ? 'purple' : user?.role === 'ORGANIZER' ? 'blue' : 'green'}>
              {user ? roleLabel[user.role] : ''}
            </Tag>
            <Button
              icon={<LogoutOutlined />}
              size="small"
              onClick={() => {
                logout()
                navigate('/login')
              }}
            >
              退出登录
            </Button>
          </Space>
        </Header>
        <Content
          className="app-content"
          data-route={
            location.pathname.startsWith('/teams')
              ? 'teams'
              : location.pathname.startsWith('/activities')
                ? 'activities'
                : location.pathname.startsWith('/profile')
                  ? 'profile'
                  : location.pathname.startsWith('/my/')
                    ? 'personal'
                    : 'default'
          }
          style={{ padding: 28 }}
        >
          <Outlet />
        </Content>
      </AntLayout>
    </AntLayout>
  )
}
