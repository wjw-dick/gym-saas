import axios from 'axios'

const http = axios.create({
  baseURL: '/api',
  timeout: 20000
})

http.interceptors.response.use(
  (response) => {
    const data = response.data
    if (data && typeof data.code === 'number' && data.code !== 0) {
      return Promise.reject(new Error(data.message || '请求失败'))
    }
    return data?.data
  },
  (error) => Promise.reject(error)
)

export const siteHome = (tenantCode: string) => http.get<any, any>(`/site/${tenantCode}/home`)
export const siteArticles = (tenantCode: string, params: any) =>
  http.get<any, any>(`/site/${tenantCode}/articles`, { params })
export const siteArticle = (tenantCode: string, id: number) =>
  http.get<any, any>(`/site/${tenantCode}/articles/${id}`)
export const siteStore = (tenantCode: string, id: number) =>
  http.get<any, any>(`/site/${tenantCode}/stores/${id}`)
export const submitLead = (tenantCode: string, body: any) =>
  http.post<any, any>(`/site/${tenantCode}/leads`, body)
