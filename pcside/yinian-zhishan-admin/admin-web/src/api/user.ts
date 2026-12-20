import request from './request'
import type { PageResult } from './types'

/** 用户档案接口 */
export interface VolunteerVO {
  id: number
  name: string
  avatar?: string
  gender?: string
  age?: number
  identity?: string
  jobType?: string
  company?: string
  phone: string
  status: string
  registeredAt?: string
  totalHours: number
  donationTimes: number
  donationAmount: number
  activityCount: number
  starHours: number
  starTimes: number
  starAmount: number
}

export interface EnterpriseVO {
  id: number
  name: string
  logo?: string
  companyType?: string
  contactName?: string
  contactPhone?: string
  status: string
  registeredAt?: string
  totalHours: number
  donationTimes: number
  donationAmount: number
  starHours: number
  starTimes: number
  starAmount: number
}

export function listVolunteers(params: Record<string, any>): Promise<PageResult<VolunteerVO>> {
  return request.get('/user/volunteer', { params }) as unknown as Promise<PageResult<VolunteerVO>>
}
export function listEnterprises(params: Record<string, any>): Promise<PageResult<EnterpriseVO>> {
  return request.get('/user/enterprise', { params }) as unknown as Promise<PageResult<EnterpriseVO>>
}
export function setVolunteerStatus(id: number, status: string): Promise<void> {
  return request.post(`/user/volunteer/${id}/status`, null, { params: { status } }) as unknown as Promise<void>
}
export function setEnterpriseStatus(id: number, status: string): Promise<void> {
  return request.post(`/user/enterprise/${id}/status`, null, { params: { status } }) as unknown as Promise<void>
}

/** 表彰公示接口 */
export interface CommendationItem {
  id: number
  targetType: string
  name: string
  phoneMasked?: string
  avatar?: string
  totalHours: number
  donationTimes: number
  donationAmount: number
  starHours: number
  starTimes: number
  starAmount: number
  maxStar: number
  topped: boolean
  hidden: boolean
}

export function commendationRanking(params: Record<string, any>): Promise<CommendationItem[]> {
  return request.get('/commendation', { params }) as unknown as Promise<CommendationItem[]>
}
export function setCommendationFlag(data: { targetType: string; targetId: number; flag: string }): Promise<void> {
  return request.post('/commendation/flag', data) as unknown as Promise<void>
}
export function removeCommendationFlag(data: { targetType: string; targetId: number; flag: string }): Promise<void> {
  return request.post('/commendation/flag/remove', data) as unknown as Promise<void>
}
