export interface ApiResponse<T> {
  code: number;
  message: string;
  data: T;
}

export interface PageResult<T> {
  records: T[];
  total: number;
  pageNum: number;
  pageSize: number;
}

export interface UserInfo {
  id: number;
  username: string;
  realName: string;
  role: number;
  status: number;
  createTime: string;
}

export interface LoginResult {
  token: string;
  tokenType: string;
  expiresIn: number;
  user: UserInfo;
}

export interface Lab {
  id: number;
  labName: string;
  capacity: number;
  openStart: string;
  openEnd: string;
  status: number;
  remark: string;
}

export interface LabPayload {
  id?: number;
  labName: string;
  capacity: number;
  openStart: string;
  openEnd: string;
  status?: number;
  remark: string;
}

export interface FixedSchedule {
  id: number;
  labId: number;
  labName: string;
  weekDay: number;
  startTime: string;
  endTime: string;
  remark: string;
}

export interface FixedSchedulePayload {
  id?: number;
  labId: number | null;
  weekDay: number;
  startTime: string;
  endTime: string;
  remark: string;
}

export interface Reservation {
  id: number;
  labId: number;
  labName: string;
  userId: number;
  username: string;
  realName: string;
  reserveDate: string;
  startTime: string;
  endTime: string;
  peopleNum: number;
  purpose: string;
  auditStatus: number;
  auditMsg: string | null;
  createTime: string;
  auditTime: string | null;
}

export interface DashboardStat {
  labTotal: number;
  enabledLabCount: number;
  todayNew: number;
  pendingCount: number;
  approvedCount: number;
  trend: { date: string; fullDate: string; count: number }[];
  statusDistribution: { status: number; label: string; count: number }[];
}

export interface UserAddPayload {
  username: string;
  password: string;
  realName: string;
}

export interface UserUpdatePayload {
  id: number;
  realName: string;
  status: number;
}

export interface UserQuery {
  pageNum: number;
  pageSize: number;
  keyword?: string;
  role?: number | "";
  status?: number | "";
}

export interface ReservationQuery {
  pageNum: number;
  pageSize: number;
  labId?: number | "";
  date?: string;
  auditStatus?: number | "";
}

export interface AuditPayload {
  id: number;
  auditStatus: number;
  auditMsg?: string;
}