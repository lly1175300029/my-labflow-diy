import { request } from "./http";
import type {
  Availability,
  Lab,
  LoginResult,
  Reservation,
  ReservationAddPayload,
  UserInfo,
} from "./types";

export const api = {
  login: (data: { username: string; password: string }) =>
    request<LoginResult>({ url: "/user/login", method: "post", data }),
  getMe: () => request<UserInfo>({ url: "/user/info" }),

  getLabs: () => request<Lab[]>({ url: "/lab/list" }),
  getLab: (id: number) => request<Lab>({ url: `/lab/${id}` }),
  getAvailability: (labId: number, date: string) =>
    request<Availability>({ url: "/reservation/availability", params: { labId, date } }),

  getMyReservations: () => request<Reservation[]>({ url: "/reservation/my" }),
  addReservation: (data: ReservationAddPayload) =>
    request<Reservation>({ url: "/reservation/add", method: "post", data }),
  cancelReservation: (id: number) =>
    request<Reservation>({ url: "/reservation/cancel", method: "put", data: { id } }),
};