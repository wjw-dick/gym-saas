import axios from 'axios'
import { showToast } from 'vant'
import { clearSession, getToken } from '../utils/session'

const http = axios.create({
  baseURL: '/api',
  timeout: 20000
})

http.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const data = response.data
    if (data && typeof data.code === 'number' && data.code !== 0) {
      showToast({ message: data.message || '请求失败', position: 'top' })
      return Promise.reject(new Error(data.message || '请求失败'))
    }
    return data?.data
  },
  (error) => {
    if (error.response?.status === 401) {
      clearSession()
      showToast({ message: '登录已失效', position: 'top' })
      setTimeout(() => { window.location.href = '/login' }, 400)
    } else {
      showToast({ message: error.response?.data?.message || error.message || '网络异常', position: 'top' })
    }
    return Promise.reject(error)
  }
)

export default http
