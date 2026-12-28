import { client, request } from "./http";
import type {
  AuditPayload,
  DashboardStat,
  FixedSchedule,
  FixedSchedulePayload,
  Lab,
  LabPayload,
  LoginResult,
  PageResult,
  Reservation,
  ReservationQuery,
  UserAddPayload,
  UserInfo,
  UserQuery,
  UserUpdatePayload,
} from "./types";

export const api = {
  login: (data: { username: string; password: string }) =>
    request<LoginResult>({ url: "/user/login", method: "post", data }),
  getMe: () => request<UserInfo>({ url: "/user/info" }),

  getDashboardStat: () => request<DashboardStat>({ url: "/reservation/stat" }),

  getUsers: (params: UserQuery) => request<PageResult<UserInfo>>({ url: "/user/list", params }),
  addUser: (data: UserAddPayload) => request<UserInfo>({ url: "/user/add", method: "post", data }),
  updateUser: (data: UserUpdatePayload) =>
    request<UserInfo>({ url: "/user/update", method: "put", data }),
  resetUserPassword: (data: { id: number; newPassword: string }) =>
    request<void>({ url: "/user/resetPwd", method: "put", data }),

  getLabs: () => request<Lab[]>({ url: "/lab/list" }),
  addLab: (data: LabPayload) => request<Lab>({ url: "/lab/add", method: "post", data }),
  updateLab: (data: LabPayload) => request<Lab>({ url: "/lab/update", method: "put", data }),
  deleteLab: (id: number) => request<void>({ url: `/lab/${id}`, method: "delete" }),
  updateLabStatus: (data: { id: number; status: number }) =>
    request<Lab>({ url: "/lab/status", method: "put", data }),

  getFixedSchedules: (labId?: number | "") =>
    request<FixedSchedule[]>({ url: "/fixedSchedule/list", params: { labId: labId || undefined } }),
  addFixedSchedule: (data: FixedSchedulePayload) =>
    request<FixedSchedule>({ url: "/fixedSchedule/add", method: "post", data }),
  updateFixedSchedule: (data: FixedSchedulePayload) =>
    request<FixedSchedule>({ url: "/fixedSchedule/update", method: "put", data }),
  deleteFixedSchedule: (id: number) =>
    request<void>({ url: `/fixedSchedule/${id}`, method: "delete" }),

  getReservations: (params: ReservationQuery) =>
    request<PageResult<Reservation>>({ url: "/reservation/all", params }),
  auditReservation: (data: AuditPayload) =>
    request<Reservation>({ url: "/reservation/audit", method: "put", data }),
  downloadReservations: async (params: Omit<ReservationQuery, "pageNum" | "pageSize">) => {
    const response = await client.get<Blob>("/reservation/export", {
      params,
      responseType: "blob",
      timeout: 60000,
    });
    return response.data;
  },
};