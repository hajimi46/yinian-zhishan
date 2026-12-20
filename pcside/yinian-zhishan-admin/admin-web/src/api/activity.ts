import request from './request'
import type { PageResult } from './types'

/** 上传图片，返回可访问 URL（存于后端 uploads 目录） */
export function uploadImage(file: File): Promise<{ url: string; filename: string }> {
  const fd = new FormData()
  fd.append('file', file)
  return request.post('/file/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } }) as unknown as Promise<{ url: string; filename: string }>
}

/** 活动接口封装 */
export interface Activity {
  id?: number
  title: string
  cover?: string
  gallery?: string
  content?: string
  meaning?: string
  place?: string
  address?: string
  lat?: number | null
  lng?: number | null
  startAt: string
  endAt: string
  deadline: string
  quota: number
  status?: string
  isRecommend?: number
  sort?: number
  cancelReason?: string
  joinedCount?: number
  waitlistCount?: number
  publishedAt?: string
  createdAt?: string
}

export function listActivities(params: Record<string, any>): Promise<PageResult<Activity>> {
  return request.get('/activity', { params }) as unknown as Promise<PageResult<Activity>>
}
export function getActivity(id: number): Promise<Activity> {
  return request.get(`/activity/${id}`) as unknown as Promise<Activity>
}
export function createActivity(data: Activity): Promise<number> {
  return request.post('/activity', data) as unknown as Promise<number>
}
export function updateActivity(id: number, data: Activity): Promise<void> {
  return request.put(`/activity/${id}`, data) as unknown as Promise<void>
}
export function publishActivity(id: number): Promise<void> {
  return request.post(`/activity/${id}/publish`) as unknown as Promise<void>
}
export function offlineActivity(id: number): Promise<void> {
  return request.post(`/activity/${id}/offline`) as unknown as Promise<void>
}
export function cancelActivity(id: number, reason: string): Promise<void> {
  return request.post(`/activity/${id}/cancel`, { reason }) as unknown as Promise<void>
}
export function finishActivity(id: number): Promise<void> {
  return request.post(`/activity/${id}/finish`) as unknown as Promise<void>
}
export function copyActivity(id: number): Promise<number> {
  return request.post(`/activity/${id}/copy`) as unknown as Promise<number>
}
export function deleteActivity(id: number): Promise<void> {
  return request.delete(`/activity/${id}`) as unknown as Promise<void>
}

/** 报名名单接口封装 */
export interface Signup {
  id: number
  activityId: number
  userType: string
  name: string
  phone: string
  status: string          // joined / waitlist / cancelled
  signupAt: string
  arriveStatus: string    // unmarked / on_time / late / absent
  arrivedAt?: string
  serviceMinutes: number
  serviceRemark?: string
}

export function listSignups(params: Record<string, any>): Promise<PageResult<Signup>> {
  return request.get('/signup', { params }) as unknown as Promise<PageResult<Signup>>
}
export function createSignup(data: { activityId: number; userType: string; targetId: number; name?: string; phone?: string }): Promise<number> {
  return request.post('/signup', data) as unknown as Promise<number>
}
export function signupOverview(activityId: number): Promise<Record<string, any>> {
  return request.get(`/signup/activity/${activityId}/overview`) as unknown as Promise<Record<string, any>>
}
export function markArrival(id: number, arriveStatus: string): Promise<void> {
  return request.post(`/signup/${id}/arrival`, { arriveStatus }) as unknown as Promise<void>
}
export function batchMarkArrival(ids: number[], arriveStatus: string): Promise<number> {
  return request.post('/signup/batch/arrival', { ids, arriveStatus }) as unknown as Promise<number>
}
export function setServiceMinutes(id: number, minutes: number, remark?: string): Promise<void> {
  return request.post(`/signup/${id}/service-minutes`, { minutes, remark }) as unknown as Promise<void>
}
export function batchSetServiceMinutes(ids: number[], minutes: number): Promise<number> {
  return request.post('/signup/batch/service-minutes', { ids, minutes }) as unknown as Promise<number>
}
export function cancelSignup(id: number): Promise<boolean> {
  return request.post(`/signup/${id}/cancel`) as unknown as Promise<boolean>
}
export function promoteSignup(id: number): Promise<void> {
  return request.post(`/signup/${id}/promote`) as unknown as Promise<void>
}
export function deleteSignup(id: number): Promise<void> {
  return request.delete(`/signup/${id}`) as unknown as Promise<void>
}
