const TOKEN_KEY = 'gym_h5_token'
const MEMBER_KEY = 'gym_h5_member'

export function getToken(): string {
  return localStorage.getItem(TOKEN_KEY) || ''
}

export function getMember(): any {
  try {
    return JSON.parse(localStorage.getItem(MEMBER_KEY) || 'null')
  } catch {
    return null
  }
}

export function setSession(data: any) {
  localStorage.setItem(TOKEN_KEY, data.token)
  localStorage.setItem(MEMBER_KEY, JSON.stringify(data.member))
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(MEMBER_KEY)
}
