/** 后端统一响应体 */
export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

/** 登录请求 */
export interface LoginRequest {
  username: string
  password: string
}

/** 菜单节点（与后端 LoginResponse.MenuNode 对应） */
export interface MenuNode {
  id: number
  name: string
  code: string
  path: string | null
  icon: string | null
  type: 'menu' | 'button'
  sort: number
  children: MenuNode[]
}

/** 登录响应 */
export interface LoginResponse {
  accessToken: string
  refreshToken: string
  userId: number
  username: string
  realName: string
  menus: MenuNode[]
  permissions: string[]
  superAdmin: boolean
}

/** 统一分页响应 */
export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  pageSize: number
}
