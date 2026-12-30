const BASE_URL = import.meta.env.VITE_API_BASE || 'http://localhost:8080/api'
const IMAGE_BASE = import.meta.env.VITE_IMAGE_BASE || BASE_URL.replace(/\/api\/?$/, '')

export function imageUrl(path) {
  if (!path) return ''
  return path.startsWith('http') ? path : IMAGE_BASE + path
}

export function request(options) {
  return new Promise((resolve, reject) => {
    const token = uni.getStorageSync('token')
    uni.request({
      url: BASE_URL + options.url,
      method: options.method || 'GET',
      data: options.data || {},
      header: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: 'Bearer ' + token } : {})
      },
      success(res) {
        const body = res.data || {}
        if (body.code === 0) {
          resolve(body.data)
        } else {
          uni.showToast({ title: body.message || '请求失败', icon: 'none' })
          reject(body)
        }
      },
      fail(err) {
        uni.showToast({ title: '网络异常，请确认后端已启动', icon: 'none' })
        reject(err)
      }
    })
  })
}

export function uploadImage(filePath) {
  return new Promise((resolve, reject) => {
    const token = uni.getStorageSync('token')
    uni.uploadFile({
      url: BASE_URL + '/upload',
      filePath,
      name: 'file',
      header: token ? { Authorization: 'Bearer ' + token } : {},
      success(res) {
        let body = {}
        try {
          body = typeof res.data === 'string' ? JSON.parse(res.data) : res.data
        } catch (e) {
          body = {}
        }
        if (body && body.code === 0) {
          resolve(body.data)
        } else {
          uni.showToast({ title: (body && body.message) || '图片上传失败', icon: 'none' })
          reject(body)
        }
      },
      fail(err) {
        uni.showToast({ title: '图片上传失败，请检查网络', icon: 'none' })
        reject(err)
      }
    })
  })
}

export const authApi = {
  login: (data) => request({ url: '/auth/login', method: 'POST', data }),
  me: () => request({ url: '/auth/me' })
}

export const catalogApi = {
  categories: () => request({ url: '/categories' }),
  locations: () => request({ url: '/locations' })
}

export const itemApi = {
  page: (type, params) => request({ url: `/${type}`, data: params }),
  detail: (type, id) => request({ url: `/${type}/${id}` }),
  create: (type, data) => request({ url: `/${type}`, method: 'POST', data })
}

export const claimApi = {
  create: (data) => request({ url: '/claims', method: 'POST', data }),
  mine: () => request({ url: '/claims/mine' }),
  received: () => request({ url: '/claims/received' }),
  review: (id, data) => request({ url: `/claims/${id}/review`, method: 'POST', data })
}

export const appointmentApi = {
  create: (data) => request({ url: '/appointments', method: 'POST', data }),
  mine: () => request({ url: '/appointments/mine' }),
  handover: (id, code) => request({ url: `/appointments/${id}/handover`, method: 'POST', data: { code } })
}

export const questionApi = {
  list: (type, id) => request({ url: `/questions/${type}/${id}` }),
  answer: (id, answer) => request({ url: `/questions/${id}/answer`, method: 'POST', data: { answer } }),
  create: (data) => request({ url: '/questions', method: 'POST', data })
}

export const messageApi = {
  conversations: () => request({ url: '/messages/conversations' }),
  withUser: (userId) => request({ url: `/messages/with/${userId}` }),
  send: (data) => request({ url: '/messages', method: 'POST', data })
}

export const notificationApi = {
  mine: () => request({ url: '/notifications/mine' }),
  read: (id) => request({ url: `/notifications/${id}/read`, method: 'POST' }),
  readAll: () => request({ url: '/notifications/read-all', method: 'POST' })
}

export const statApi = {
  overview: () => request({ url: '/stats/overview' })
}
