import axios from 'axios'
import { ElMessage } from 'element-plus'
import { getToken, logout } from '../utils/auth'

const http = axios.create({
  baseURL: '/api',
  timeout: 20000
})

http.interceptors.request.use((config) => {
  const url = config.url || ''
  const realm = url.startsWith('/platform') ? 'platform' : 'tenant'
  const token = getToken(realm)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const data = response.data
    if (data && typeof data.code === 'number' && data.code !== 0) {
      ElMessage.error(data.message || '请求失败')
      return Promise.reject(new Error(data.message || '请求失败'))
    }
    return data?.data
  },
  (error) => {
    const status = error.response?.status
    const message = error.response?.data?.message || error.message || '网络异常'
    if (status === 401) {
      const path = window.location.pathname
      const realm = path.startsWith('/platform') ? 'platform' : 'tenant'
      logout(realm)
      ElMessage.error('登录已失效，请重新登录')
      setTimeout(() => {
        window.location.href = realm === 'platform' ? '/platform/login' : '/tenant/login'
      }, 500)
    } else {
      ElMessage.error(message)
    }
    return Promise.reject(error)
  }
)

export default http
