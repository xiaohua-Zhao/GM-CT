import { getCurrentUser } from '../api/auth'
import { updateAuthUser } from './auth'

let pendingSync = null

// 从后端拉取最新用户信息与权限并写回本地缓存；并发调用共用同一个请求。
export async function syncCurrentUserPermissions() {
  if (pendingSync) return pendingSync
  pendingSync = (async () => {
    try {
      const response = await getCurrentUser()
      if (response.data?.code === 0) {
        updateAuthUser(response.data.data)
        return response.data.data
      }
      return null
    } catch {
      return null
    } finally {
      pendingSync = null
    }
  })()
  return pendingSync
}