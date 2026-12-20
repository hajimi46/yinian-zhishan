import request from './request'
import type { PageResult } from './types'

/** 用餐老人 */
export interface Elder {
  id?: number
  name: string
  gender?: string
  birthDate?: string
  age?: number
  phone?: string
  idCard?: string
  community?: string
  address?: string
  mealCardNo?: string
  guardianName?: string
  guardianPhone?: string
  status?: string
  remark?: string
}

export function listElders(params: Record<string, any>): Promise<PageResult<Elder>> {
  return request.get('/elder', { params }) as unknown as Promise<PageResult<Elder>>
}
export function getElder(id: number): Promise<Elder> {
  return request.get(`/elder/${id}`) as unknown as Promise<Elder>
}
export function createElder(data: Elder): Promise<number> {
  return request.post('/elder', data) as unknown as Promise<number>
}
export function updateElder(id: number, data: Elder): Promise<void> {
  return request.put(`/elder/${id}`, data) as unknown as Promise<void>
}
export function setElderStatus(id: number, status: string): Promise<void> {
  return request.post(`/elder/${id}/status`, null, { params: { status } }) as unknown as Promise<void>
}
export function deleteElder(id: number): Promise<void> {
  return request.delete(`/elder/${id}`) as unknown as Promise<void>
}

/** 用餐记录 */
export interface MealRecord {
  id?: number
  elderId: number
  elderName?: string
  mealDate: string
  mealType: string
  amount?: number
  remark?: string
}
export function listMeals(params: Record<string, any>): Promise<PageResult<MealRecord>> {
  return request.get('/meal', { params }) as unknown as Promise<PageResult<MealRecord>>
}
export function createMeal(data: MealRecord): Promise<number> {
  return request.post('/meal', data) as unknown as Promise<number>
}
export function updateMeal(id: number, data: MealRecord): Promise<void> {
  return request.put(`/meal/${id}`, data) as unknown as Promise<void>
}
export function deleteMeal(id: number): Promise<void> {
  return request.delete(`/meal/${id}`) as unknown as Promise<void>
}
