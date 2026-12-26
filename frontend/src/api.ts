import { QueryClient, useQuery } from "@tanstack/react-query";

export type Role = "patient" | "doctor";
export type Account = {
  id: string;
  fullName: string;
  email: string;
  role: string;
  patientId?: string;
  phone?: string;
  dateOfBirth?: string;
  gender?: string;
  bloodGroup?: string;
  address?: string;
  emergencyContactName?: string;
  emergencyContactPhone?: string;
};
export type Specialty = { id: string; name: string };
export type Doctor = {
  id: string;
  fullName: string;
  qualification: string;
  experienceYears: number;
  consultationFee: number;
  bio: string;
  verificationStatus: string;
  specializations: Specialty[];
};
export type Slot = {
  id: string;
  startAt: string;
  endAt: string;
  status: string;
};
export type Visit = Omit<Slot, "id"> & {
  appointmentId: string;
  patientId: string;
  doctorId: string;
  slotId: string;
  patientName: string;
  doctorName: string;
  reason: string;
  cancellationReason: string;
};
export type Allergy = {
  id: string;
  allergen: string;
  reaction?: string;
  severity?: string;
};
export type Note = {
  diagnosis: string;
  symptoms?: string;
  treatmentPlan?: string;
  followUpDate?: string;
  finalizedAt?: string;
};
export type Session = {
  status: "ACTIVE" | "WAITING" | "ENDED" | "FAILED";
  startedAt?: string;
  endedAt?: string;
};
export type Ticket = { roomId: string; roomToken: string; expiresAt: string };
export type Item = {
  id: string;
  medicineName: string;
  dosage: string;
  frequency: string;
  duration: string;
  instructions: string;
};
export type Rx = {
  id: string;
  appointmentId: string;
  status: string;
  instructions?: string;
  issuedAt?: string;
  items: Item[];
};
export type Doc = {
  id: string;
  appointmentId?: string;
  uploadedBy: string;
  documentType: string;
  documentName: string;
  mimeType: string;
  fileSize: number;
  uploadedAt: string;
};
export type Alert = {
  id: string;
  title: string;
  message: string;
  notificationType: string;
  isRead: boolean;
  createdAt: string;
};
export const cache = new QueryClient({
  defaultOptions: {
    queries: {
      retry: false,
      // A different participant can change the visit while this tab is on another screen.
      staleTime: 0,
      gcTime: 300000,
      refetchOnWindowFocus: true,
    },
  },
});
export const token = () => sessionStorage.getItem("mc.access");
export function identity(value = token()) {
  try {
    const claims = JSON.parse(
      atob(value!.split(".")[1].replaceAll("-", "+").replaceAll("_", "/")),
    );
    if (
      claims.exp * 1000 > Date.now() &&
      ["PATIENT", "DOCTOR"].includes(claims.role)
    )
      return {
        role: claims.role.toLowerCase() as Role,
        id: String(claims.sub),
        expires: claims.exp * 1000,
      };
  } catch {
    /* No valid session in this tab. */
  }
  return null;
}
export class ApiError extends Error {
  constructor(
    public status: number,
    message: string,
  ) {
    super(message);
  }
}
const messages: Record<number, string> = {
  400: "Check the fields and try again.",
  401: "Your login has expired. Sign in again.",
  403: "You do not have permission for this action.",
  404: "This record is unavailable.",
  409: "This record has changed or conflicts with another entry. Refresh and try again.",
  413: "Choose a file smaller than 5 MiB.",
  415: "Choose a valid PDF, JPEG or PNG.",
  429: "Too many attempts. Wait a minute and retry.",
  503: "This service needs configuration or is temporarily unavailable.",
};
async function request<T>(
  path: string,
  method = "GET",
  body?: unknown,
  binary = false,
): Promise<T> {
  const access = token();
  const headers = new Headers();
  if (access && (!path.startsWith("/auth/") || path === "/auth/logout"))
    headers.set("Authorization", "Bearer " + access);
  const data = body instanceof FormData ? body : JSON.stringify(body);
  if (typeof data === "string") headers.set("Content-Type", "application/json");
  const res = await fetch("/api/v1" + path, {
    method,
    body: data,
    headers,
    cache: "no-store",
    credentials: "omit",
  }).catch(() => {
    throw new Error("Cannot reach MediConnect. Check your connection.");
  });
  if (!res.ok) {
    if (
      res.status === 401 &&
      access === token() &&
      headers.has("Authorization")
    )
      window.dispatchEvent(new Event("sessionexpired"));
    const msg =
      path === "/auth/login" && res.status === 401
        ? "Incorrect email or password."
        : path.startsWith("/auth/register") && res.status === 409
          ? "This email or licence number is already registered."
          : path === "/appointments" && res.status === 409
            ? "This slot is no longer available. Please choose another."
            : path.includes("slots") && res.status === 409
              ? "This slot overlaps another or has a booking."
              : messages[res.status];
    throw new ApiError(
      res.status,
      msg ||
        "Could not complete this request. Check that the server is running.",
    );
  }
  if (binary) return (await res.blob()) as T;
  const text = await res.text();
  return (text ? JSON.parse(text) : undefined) as T;
}
const get = <T>(p: string) => request<T>(p);
const post = <T = void>(p: string, b?: unknown) => request<T>(p, "POST", b);
const patch = <T = void>(p: string, b?: unknown) => request<T>(p, "PATCH", b);
const del = (p: string) => request<void>(p, "DELETE");
const optional = async <T>(p: string) => {
  try {
    return await get<T>(p);
  } catch (e) {
    if (e instanceof ApiError && e.status === 404) return null;
    throw e;
  }
};
const own = (role: Role) => "/" + role + "s/me";
const visit = (id: string) => "/appointments/" + id;
const consultation = (id: string) => visit(id) + "/consultation";
const drVisit = (id: string) => "/doctors/me" + visit(id);
const rx = (id: string) => "/prescriptions/" + id;
const allergy = "/patients/me/allergies",
  slots = "/doctors/me/slots",
  docs = "/patients/me/documents";
export const api = {
  login: (email: string, password: string) =>
    post<{ accessToken: string }>("/auth/login", { email, password }),
  logout: () => post("/auth/logout"),
  register: (role: Role, data: unknown) => post("/auth/register/" + role, data),
  forgot: (email: string) => post("/auth/forgot-password", { email }),
  reset: (token: string, newPassword: string) =>
    post("/auth/reset-password", { token, newPassword }),
  me: (role: Role) => get<Account>(own(role)),
  updatePatient: (data: unknown) => patch<Account>("/patients/me", data),
  allergies: () => get<Allergy[]>(allergy),
  saveAllergy: (data: unknown, id?: string) =>
    id
      ? request<Allergy>(allergy + "/" + id, "PUT", data)
      : post<Allergy>(allergy, data),
  removeAllergy: (id: string) => del(allergy + "/" + id),
  profile: () => get<Doctor>("/doctors/me/profile"),
  updateDoctor: (data: unknown) => patch<Doctor>("/doctors/me/profile", data),
  specialties: () => get<Specialty[]>("/specializations"),
  link: (id: string, add: boolean) =>
    request<void>("/doctors/me/specializations/" + id, add ? "PUT" : "DELETE"),
  search: (filters: Record<string, string>) =>
    get<Doctor[]>("/doctors?" + new URLSearchParams(filters)),
  doctor: (id: string) => get<Doctor>("/doctors/" + id),
  bookable: (id: string) => get<Slot[]>("/doctors/" + id + "/slots"),
  slots: () => get<Slot[]>(slots),
  createSlot: (startAt: string, endAt: string) =>
    post<Slot>(slots, { startAt, endAt }),
  block: (id: string, blocked: boolean) => patch(slots + "/" + id, { blocked }),
  removeSlot: (id: string) => del(slots + "/" + id),
  book: (slotId: string, reason: string) =>
    post<{ appointmentId: string }>("/appointments", { slotId, reason }),
  visits: (role: Role) => get<Visit[]>(own(role) + "/appointments"),
  visit: (id: string) => get<Visit>(visit(id)),
  transition: (
    id: string,
    action: "cancel" | "complete" | "no-show",
    reason?: string,
  ) => post(visit(id) + "/" + action, reason ? { reason } : undefined),
  session: (id: string) => optional<Session>(consultation(id)),
  join: (id: string) => post<Ticket>(consultation(id) + "/join"),
  connected: (id: string, roomToken: string) =>
    post<Session>(consultation(id) + "/connected", { roomToken }),
  end: (id: string, failed = false) =>
    post<Session>(consultation(id) + "/end?failed=" + failed),
  note: (id: string) => optional<Note>(visit(id) + "/notes"),
  writeNote: (id: string, data: unknown) =>
    post<Note>(visit(id) + "/notes", data),
  files: (id?: string) => get<Doc[]>(id ? drVisit(id) + "/documents" : docs),
  file: (id: string) => get<Doc>("/documents/" + id),
  upload: (data: FormData, patientId?: string) =>
    post<Doc>(patientId ? "/patients/" + patientId + "/documents" : docs, data),
  bytes: (id: string, mode: "preview" | "download") =>
    request<Blob>("/documents/" + id + "/" + mode, "GET", undefined, true),
  prescriptions: () => get<Rx[]>("/patients/me/prescriptions"),
  prescription: (id: string) => get<Rx>(rx(id)),
  draft: (id: string) => optional<Rx>(drVisit(id) + "/prescription"),
  createRx: (id: string, instructions: string) =>
    post<Rx>(visit(id) + "/prescriptions", { instructions }),
  saveItem: (id: string, b: unknown, itemId?: string) =>
    itemId
      ? patch<Rx>(rx(id) + "/items/" + itemId, b)
      : post<Rx>(rx(id) + "/items", b),
  issue: (id: string) => post<Rx>(rx(id) + "/issue"),
  alerts: (page: number) => get<Alert[]>("/notifications?size=10&page=" + page),
  unread: () => get<{ unreadCount: number }>("/notifications/unread-count"),
  read: (id: string) => patch<Alert>("/notifications/" + id + "/read"),
};
export function useData<T>(
  key: unknown[],
  queryFn: () => Promise<T>,
  enabled = true,
  refetchInterval?: number,
) {
  return useQuery({ queryKey: key, queryFn, enabled, refetchInterval });
}
