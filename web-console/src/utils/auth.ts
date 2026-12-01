const PLATFORM_TOKEN = 'gym_platform_token'
const PLATFORM_USER = 'gym_platform_user'
const TENANT_TOKEN = 'gym_tenant_token'
const TENANT_USER = 'gym_tenant_user'

export type Realm = 'platform' | 'tenant'

export function getToken(realm: Realm): string {
  return localStorage.getItem(realm === 'platform' ? PLATFORM_TOKEN : TENANT_TOKEN) || ''
}

export function getUser(realm: Realm): any {
  try {
    return JSON.parse(localStorage.getItem(realm === 'platform' ? PLATFORM_USER : TENANT_USER) || 'null')
  } catch {
    return null
  }
}

export function setLogin(realm: Realm, data: any) {
  if (realm === 'platform') {
    localStorage.setItem(PLATFORM_TOKEN, data.token)
    localStorage.setItem(PLATFORM_USER, JSON.stringify(data.user))
  } else {
    localStorage.setItem(TENANT_TOKEN, data.token)
    localStorage.setItem(TENANT_USER, JSON.stringify(data.user))
  }
}

export function logout(realm: Realm) {
  if (realm === 'platform') {
    localStorage.removeItem(PLATFORM_TOKEN)
    localStorage.removeItem(PLATFORM_USER)
  } else {
    localStorage.removeItem(TENANT_TOKEN)
    localStorage.removeItem(TENANT_USER)
  }
}
