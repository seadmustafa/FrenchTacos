export type Language = 'SQ' | 'EN' | 'IT' | 'ES'
export type VisitKind = 'STAMP' | 'REWARD' | 'PAID'

export interface Visit {
  productName: string
  kind: VisitKind
  stampNumber: number | null
  createdAt: string
}

export interface CodeSent {
  challengeId: string
  email: string
  expiresAt: string
  resendAt: string
}

export interface Card {
  name: string
  language: Language
  stamps: number
  stampsRequired: number
  rewardReady: boolean
  cardCode: string
  qrPayload: string
  lastVisit: Visit | null
}

export interface History {
  stamps: number
  memberSince: string
  visits: Visit[]
}

export interface Profile {
  name: string
  email: string
  language: Language
  marketingOptIn: boolean
  memberSince: string
  visitCount: number
  rewardCount: number
}

export interface Roster {
  registerName: string
  staff: { id: string; name: string }[]
}

export interface StaffMe {
  name: string
  registerName: string
  stampsToday: number
  rewardsToday: number
}

export interface CustomerCard {
  customerId: string
  name: string
  cardCode: string
  stamps: number
  stampsRequired: number
  rewardReady: boolean
  recentVisits: Visit[]
}

export interface Receipt {
  visitId: string
  customerName: string
  productName: string
  kind: VisitKind
  stamps: number
  createdAt: string
  undoUntil: string
}

export interface Dashboard {
  from: string
  to: string
  totals: { visits: number; customers: number; returningCustomers: number; rewards: number; newCustomers: number }
  previousVisits: number
  daily: { day: string; visits: number }[]
  topProducts: { name: string; visits: number }[]
}

export interface RecentVisit {
  id: string
  createdAt: string
  customerName: string | null
  productName: string
  kind: VisitKind
  stampNumber: number | null
  staffName: string
}

export interface CustomerRow {
  id: string
  name: string
  email: string
  stamps: number
  language: Language
  marketingOptIn: boolean
  visits: number
  lastVisitAt: string | null
}

export interface CustomerPage {
  items: CustomerRow[]
  page: number
  pageSize: number
  matching: number
  total: number
  rewardsReady: number
}

export interface CustomerDetail {
  id: string
  name: string
  email: string
  cardCode: string
  stamps: number
  language: Language
  marketingOptIn: boolean
  createdAt: string
  deletionRequestedAt: string | null
  visits: Visit[]
}

export interface DeletionRequest {
  customerId: string
  name: string
  requestedAt: string
  deadline: string
}

export interface AccessEntry {
  id: string
  actor: string
  action: 'VIEWED_CUSTOMER' | 'EXPORTED_CUSTOMERS' | 'ERASED_CUSTOMER' | 'ERASED_INACTIVE' | 'ERASED_OVERDUE'
  customerName: string | null
  amount: number | null
  createdAt: string
}

export interface Product {
  id: string
  name: string
  active: boolean
  sortOrder: number
}

export interface StaffRow {
  id: string
  name: string
  active: boolean
}

export interface Register {
  id: string
  name: string
  pairedAt: string | null
}

export interface PairingCode {
  registerName: string
  code: string
  expiresAt: string
}
