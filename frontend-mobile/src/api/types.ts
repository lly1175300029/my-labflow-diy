export interface ApiResponse<T> {
  code: number;
  message: string;
  data: T;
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

export interface AvailabilitySlot {
  startTime: string;
  endTime: string;
  status: string;
  remark: string;
}

export interface Availability {
  labId: number;
  labName: string;
  capacity: number;
  date: string;
  weekDay: number;
  open: boolean;
  openStart: string;
  openEnd: string;
  slots: AvailabilitySlot[];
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

export interface ReservationAddPayload {
  labId: number;
  reserveDate: string;
  startTime: string;
  endTime: string;
  peopleNum: number;
  purpose: string;
}