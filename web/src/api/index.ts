import http from './http'

const request = <T = any>(config: any): Promise<T> => http.request(config) as unknown as Promise<T>

export const authApi = {
  login: (data: any) => request({ url: '/auth/login', method: 'post', data }),
  register: (data: any) => request({ url: '/auth/register', method: 'post', data }),
  me: () => request({ url: '/auth/me' }),
  verify: (data: any) => request({ url: '/auth/verify', method: 'post', data })
}

export const catalogApi = {
  categories: () => request({ url: '/categories' }),
  locations: () => request({ url: '/locations' })
}

export const lostApi = {
  page: (params: any) => request({ url: '/lost', params }),
  detail: (id: number | string) => request({ url: `/lost/${id}` }),
  create: (data: any) => request({ url: '/lost', method: 'post', data }),
  update: (id: number | string, data: any) => request({ url: `/lost/${id}`, method: 'put', data }),
  remove: (id: number | string) => request({ url: `/lost/${id}`, method: 'delete' }),
  mine: (params: any) => request({ url: '/lost/mine', params })
}

export const foundApi = {
  page: (params: any) => request({ url: '/found', params }),
  detail: (id: number | string) => request({ url: `/found/${id}` }),
  create: (data: any) => request({ url: '/found', method: 'post', data }),
  update: (id: number | string, data: any) => request({ url: `/found/${id}`, method: 'put', data }),
  remove: (id: number | string) => request({ url: `/found/${id}`, method: 'delete' }),
  mine: (params: any) => request({ url: '/found/mine', params })
}

export const matchApi = {
  forLost: (id: number | string) => request({ url: `/matches/lost/${id}` }),
  forFound: (id: number | string) => request({ url: `/matches/found/${id}` }),
  run: (data: any) => request({ url: '/matches/run', method: 'post', data }),
  status: (id: number | string, status: string) =>
    request({ url: `/matches/${id}/status`, method: 'patch', data: { status } })
}

export const claimApi = {
  create: (data: any) => request({ url: '/claims', method: 'post', data }),
  mine: () => request({ url: '/claims/mine' }),
  received: () => request({ url: '/claims/received' }),
  review: (id: number | string, data: any) =>
    request({ url: `/claims/${id}/review`, method: 'patch', data })
}

export const appointmentApi = {
  create: (data: any) => request({ url: '/appointments', method: 'post', data }),
  mine: () => request({ url: '/appointments/mine' }),
  status: (id: number | string, status: string) =>
    request({ url: `/appointments/${id}/status`, method: 'patch', data: { status } }),
  handover: (id: number | string, code: string) =>
    request({ url: `/appointments/${id}/handover`, method: 'post', data: { code } })
}

export const messageApi = {
  send: (data: any) => request({ url: '/messages', method: 'post', data }),
  withUser: (userId: number | string) => request({ url: `/messages/with/${userId}` }),
  conversations: () => request({ url: '/messages/conversations' })
}

export const notificationApi = {
  mine: (unreadOnly?: boolean) => request({ url: '/notifications/mine', params: { unreadOnly } }),
  unreadCount: () => request({ url: '/notifications/unread-count' }),
  read: (id: number | string) => request({ url: `/notifications/${id}/read`, method: 'patch' }),
  readAll: () => request({ url: '/notifications/read-all', method: 'patch' })
}

export const reportApi = {
  create: (data: any) => request({ url: '/reports', method: 'post', data }),
  mine: () => request({ url: '/reports/mine' })
}

export const questionApi = {
  list: (type: string, id: number | string) => request({ url: `/questions/${type}/${id}` }),
  create: (data: any) => request({ url: '/questions', method: 'post', data }),
  answer: (id: number | string, answer: string) =>
    request({ url: `/questions/${id}/answer`, method: 'post', data: { answer } })
}

export const statApi = {
  overview: () => request({ url: '/stats/overview' }),
  categories: () => request({ url: '/stats/categories' }),
  trend: () => request({ url: '/stats/trend' }),
  locations: () => request({ url: '/stats/locations' })
}

export const adminApi = {
  users: () => request({ url: '/admin/users' }),
  verifications: (status?: string) => request({ url: '/admin/verifications', params: { status } }),
  reviewVerification: (id: number | string, data: any) =>
    request({ url: `/admin/verifications/${id}`, method: 'patch', data }),
  claims: (status?: string) => request({ url: '/admin/claims', params: { status } }),
  reports: (status?: string) => request({ url: '/admin/reports', params: { status } }),
  handleReport: (id: number | string, data: any) =>
    request({ url: `/admin/reports/${id}`, method: 'patch', data }),
  disputes: (status?: string) => request({ url: '/admin/disputes', params: { status } }),
  handleDispute: (id: number | string, data: any) =>
    request({ url: `/admin/disputes/${id}`, method: 'patch', data })
}

export const uploadApi = {
  upload: (file: File) => {
    const form = new FormData()
    form.append('file', file)
    return request({ url: '/upload', method: 'post', data: form, headers: { 'Content-Type': 'multipart/form-data' } })
  }
}
