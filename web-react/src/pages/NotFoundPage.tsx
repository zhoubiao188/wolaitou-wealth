import { Button, Result } from 'antd'
import { useNavigate } from 'react-router-dom'

export default function NotFoundPage() {
  const navigate = useNavigate()
  return (
    <Result
      status="404"
      title="页面不存在"
      subTitle="你访问的运营页面可能已被移动或删除。"
      extra={
        <Button type="primary" onClick={() => navigate('/dashboard')}>
          返回数据概览
        </Button>
      }
    />
  )
}
