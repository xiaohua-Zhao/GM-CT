import http from './http'

// 一次性拉取全部业务状态枚举与公共信息字典选项。
export function getAllOptions() {
  return http.get('/sys/options')
}
