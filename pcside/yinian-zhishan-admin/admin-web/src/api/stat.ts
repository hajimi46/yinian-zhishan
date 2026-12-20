import request from './request'

/** 统计分析接口。所有指标由后端从明细表实时聚合。 */
export type Period = 'day' | 'month' | 'year'

export interface StatCards {
  [key: string]: number | string
}

export interface NamedValue {
  name: string
  value: number
}

export interface TrendPoint {
  label: string
  added?: number
  cumulative?: number
  count?: number
  amount?: number
}

export interface RankRow {
  [key: string]: string | number | null | undefined
}

export interface StatResult {
  cards: StatCards
  trend?: TrendPoint[] | { rows: TrendPoint[] }
  composition?: NamedValue[]
  mealFreq?: NamedValue[]
  ageDist?: NamedValue[]
  freq?: NamedValue[]
  ranking?: RankRow[]
  rankByAmount?: RankRow[]
  rankByCount?: RankRow[]
}

export interface WorkbenchStat {
  pendingDonations: number
  ongoingActivities: number
  weeklySignups: number
  monthlyNewUsers: number
  last7: { date: string; signups: number; donations: number }[]
}

export function statUser(period: Period = 'month'): Promise<StatResult> {
  return request.get('/stat/user', { params: { period } }) as unknown as Promise<StatResult>
}

export function statElder(period: Period = 'month'): Promise<StatResult> {
  return request.get('/stat/elder', { params: { period } }) as unknown as Promise<StatResult>
}

export function statVolunteer(): Promise<StatResult> {
  return request.get('/stat/volunteer') as unknown as Promise<StatResult>
}

export function statDonation(period: Period = 'month'): Promise<StatResult> {
  return request.get('/stat/donation', { params: { period } }) as unknown as Promise<StatResult>
}

export function statWorkbench(): Promise<WorkbenchStat> {
  return request.get('/stat/workbench') as unknown as Promise<WorkbenchStat>
}
