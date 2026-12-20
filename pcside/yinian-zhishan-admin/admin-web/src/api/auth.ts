import request from './request'
import type { ApiResult, LoginRequest, LoginResponse } from './types'

export function login(data: LoginRequest): Promise<LoginResponse> {
  return request.post<LoginResponse>('/auth/login', data) as unknown as Promise<LoginResponse>
}

export function fetchMe(): Promise<Record<string, unknown>> {
  return request.get<Record<string, unknown>>('/auth/me') as unknown as Promise<Record<string, unknown>>
}

export function logout(): Promise<void> {
  return request.post<void>('/auth/logout') as unknown as Promise<void>
}

export function fetchVersion(): Promise<Record<string, string>> {
  return request.get<Record<string, string>>('/auth/version') as unknown as Promise<Record<string, string>>
}

export type { ApiResult }
