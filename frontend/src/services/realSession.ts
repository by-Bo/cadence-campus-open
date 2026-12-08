import { ref } from 'vue'
import { authApi, type SessionResponse } from './apiContracts'
import { clearAccessToken, hasAccessToken } from './api'
import type { Role } from '../platform'

export const realModeActive = ref(sessionStorage.getItem('cadence.real-mode') === '1' || hasAccessToken())
export const realSession = ref<Omit<SessionResponse, 'accessToken'> | null>(null)
let flight: Promise<boolean> | undefined
const roles = new Set<Role>(['student','teacher','counselor','academic','logistics','technician','operator','admin'])

export function acceptRealSession(session: Omit<SessionResponse, 'accessToken'>) {
  if (!hasAccessToken() || !roles.has(session.activeRole) || !session.roles.includes(session.activeRole) || !session.accountId) {
    clearAccessToken(); realSession.value = null
    throw new Error('服务端返回的登录身份无效')
  }
  const { accountId, displayName, activeRole, roles: granted, mustChangePassword, permissions, expiresAt } = session
  realModeActive.value = true; sessionStorage.setItem('cadence.real-mode','1')
  realSession.value = { accountId, displayName, activeRole, roles: granted, mustChangePassword, permissions, expiresAt }
}
export async function restoreRealSession(): Promise<boolean> {
  if (!hasAccessToken()) { realSession.value = null; return false }
  if (realSession.value) return true
  if (!flight) flight = authApi.me().then(session => { acceptRealSession(session); return true })
    .catch(() => { clearAccessToken(); realSession.value = null; return false }).finally(() => { flight = undefined })
  return flight
}
export async function switchRealRole(role: Role) {
  if (!realSession.value?.roles.includes(role)) throw new Error('该身份未获授权')
  const session = await authApi.switchRole(role)
  acceptRealSession(session)
  return session
}
export async function logoutReal() {
  try { if (hasAccessToken()) await authApi.logout() }
  finally { clearAccessToken(); realSession.value = null; realModeActive.value = false; sessionStorage.removeItem('cadence.real-mode') }
}
window.addEventListener('campus:session-changed', () => { if (!hasAccessToken()) realSession.value = null })
window.addEventListener('campus:session-expired', () => { realSession.value = null })

export function enterDemoMode() { realModeActive.value = false; sessionStorage.removeItem('cadence.real-mode'); clearAccessToken(); realSession.value=null }
