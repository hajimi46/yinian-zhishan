import request from './request'
import type { PageResult } from './types'

/** 捐赠信息 */
export interface Donation {
  id?: number
  donorType: string          // personal / enterprise / public
  donorName: string
  donorPhone?: string
  enterpriseId?: number | null
  volunteerId?: number | null
  activityId?: number | null
  itemName?: string
  itemQty?: number
  amount: number
  images?: string            // JSON 数组字符串
  occurredAt?: string
  source?: string            // admin / miniapp
  auditStatus?: string       // pending / approved / rejected
  auditBy?: number
  auditAt?: string
  auditRemark?: string
  remark?: string
}
export function listDonations(params: Record<string, any>): Promise<PageResult<Donation>> {
  return request.get('/donation', { params }) as unknown as Promise<PageResult<Donation>>
}
export function getDonation(id: number): Promise<Donation> {
  return request.get(`/donation/${id}`) as unknown as Promise<Donation>
}
export function createDonation(data: Donation): Promise<number> {
  return request.post('/donation', data) as unknown as Promise<number>
}
export function updateDonation(id: number, data: Donation): Promise<void> {
  return request.put(`/donation/${id}`, data) as unknown as Promise<void>
}
export function auditDonation(id: number, action: string, reason?: string): Promise<void> {
  return request.post(`/donation/${id}/audit`, { action, reason }) as unknown as Promise<void>
}
export function revokeDonation(id: number): Promise<void> {
  return request.post(`/donation/${id}/revoke`) as unknown as Promise<void>
}
export function deleteDonation(id: number): Promise<void> {
  return request.delete(`/donation/${id}`) as unknown as Promise<void>
}

/** 资讯 */
export interface Article {
  id?: number
  title: string
  cover?: string
  summary?: string
  content?: string
  author?: string
  sourceType?: string        // original / wechat_mp
  mpUrl?: string
  status?: string            // draft / published / offline
  publishAt?: string
  isTop?: number
  viewCount?: number
}
export function listArticles(params: Record<string, any>): Promise<PageResult<Article>> {
  return request.get('/article', { params }) as unknown as Promise<PageResult<Article>>
}
export function getArticle(id: number): Promise<Article> {
  return request.get(`/article/${id}`) as unknown as Promise<Article>
}
export function createArticle(data: Article): Promise<number> {
  return request.post('/article', data) as unknown as Promise<number>
}
export function updateArticle(id: number, data: Article): Promise<void> {
  return request.put(`/article/${id}`, data) as unknown as Promise<void>
}
export function publishArticle(id: number): Promise<void> {
  return request.post(`/article/${id}/publish`) as unknown as Promise<void>
}
export function offlineArticle(id: number): Promise<void> {
  return request.post(`/article/${id}/offline`) as unknown as Promise<void>
}
export function setArticleTop(id: number, isTop: number): Promise<void> {
  return request.post(`/article/${id}/top`, null, { params: { isTop } }) as unknown as Promise<void>
}
export function deleteArticle(id: number): Promise<void> {
  return request.delete(`/article/${id}`) as unknown as Promise<void>
}
