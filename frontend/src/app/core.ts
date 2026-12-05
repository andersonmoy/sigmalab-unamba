import { computed, inject, Injectable, signal } from "@angular/core";
import { HttpClient, HttpErrorResponse } from "@angular/common/http";
import { firstValueFrom } from "rxjs";
import { CanActivateFn, Router } from "@angular/router";

export interface Grant {
  role: string;
  labId: string | null;
}
export interface Account {
  id: string;
  username: string;
  name: string;
  active: boolean;
  mustChange: boolean;
  version: number;
  grants: Grant[];
}
export interface Lab {
  location: string;
  capacity: number;
  version: number;
  id: string;
  code: string;
  name: string;
  active: boolean;
}
export interface Audit {
  id: number;
  actor: string;
  action: string;
  target: string;
  detail: string;
  at: string;
}
export const ROLE_LABELS: Record<string, string> = {
  ADMIN: "Administrador",
  ENCARGADO: "Encargado",
  TECNICO: "Técnico",
  DOCENTE: "Docente",
  ESTUDIANTE: "Estudiante",
};
export const ACTION_LABELS: Record<string, string> = {
  EQUIPMENT_CREATED: "Equipo registrado",
  EQUIPMENT_UPDATED: "Equipo actualizado",
  LAB_CREATED: "Laboratorio creado",
  LAB_UPDATED: "Laboratorio actualizado",
  INCIDENT_REPORTED: "Incidencia registrada",
  INCIDENT_ASIGNADA: "Incidencia asignada",
  INCIDENT_EN_ATENCION: "Atención iniciada",
  INCIDENT_EN_ESPERA: "Atención en espera",
  INCIDENT_RESUELTA: "Incidencia resuelta",
  INCIDENT_CERRADA: "Incidencia cerrada",
  INCIDENT_CANCELADA: "Incidencia cancelada",
  ORDER_CREATED: "Orden creada",
  ORDER_EN_EJECUCION: "Mantenimiento iniciado",
  ORDER_FINALIZADA: "Mantenimiento finalizado",
  ORDER_VERIFICADA: "Mantenimiento verificado",
  ORDER_CANCELADA: "Orden cancelada",
  ORDER_COST: "Costo registrado",
  LAB_HOURS: "Horario actualizado",
  RESERVATION_REQUESTED: "Reserva solicitada",
  RESERVATION_DIRECT: "Reserva operativa registrada",
  RESERVATION_APROBADA: "Reserva aprobada",
  RESERVATION_RECHAZADA: "Reserva rechazada",
  RESERVATION_CANCELADA: "Reserva cancelada",
  CALENDAR_BLOCK: "Horario bloqueado",
  CALENDAR_UNBLOCK: "Horario liberado",
  LOGIN: "Inicio de sesión",
  LOGOUT: "Cierre de sesión",
  LOGIN_FAILED: "Acceso rechazado",
  USER_CREATED: "Cuenta creada",
  USER_UPDATED: "Cuenta actualizada",
  RESET_ISSUED: "Recuperación emitida",
  PASSWORD_CHANGED: "Clave actualizada",
  PASSWORD_RECOVERED: "Acceso recuperado",
};
export function errorText(e: unknown): string {
  return e instanceof Error ? e.message : "No se pudo completar la operación.";
}
export function peruDate(value: string): string {
  return new Date(value).toLocaleString("es-PE", { timeZone: "America/Lima" });
}

@Injectable({ providedIn: "root" })
export class ApiService {
  private http = inject(HttpClient);
  readonly expired = signal(0);
  async request<T>(
    path: string,
    method = "GET",
    data?: unknown,
    form = false,
  ): Promise<T> {
    try {
      const headers: Record<string, string> = {};
      if (method !== "GET") {
        const csrf = await firstValueFrom(
          this.http.get<{ token: string; headerName: string }>(
            "/api/v1/auth/csrf",
          ),
        );
        headers[csrf.headerName] = csrf.token;
        headers["Content-Type"] = form
          ? "application/x-www-form-urlencoded"
          : "application/json";
      }
      const body = form
        ? new URLSearchParams(data as Record<string, string>).toString()
        : data;
      return await firstValueFrom(
        this.http.request<T>(method, "/api/v1" + path, { headers, body }),
      );
    } catch (e) {
      if (e instanceof HttpErrorResponse) {
        if (e.status === 401 && path !== "/auth/login")
          this.expired.update((n) => n + 1);
        throw new Error(
          e.status === 0
            ? "No se pudo conectar con el servidor. Compruebe que SIGMALAB esté iniciado."
            : e.error?.message || "No se pudo completar la operación.",
        );
      }
      throw e;
    }
  }
}
@Injectable({ providedIn: "root" })
export class AuthService {
  api = inject(ApiService);
  readonly me = signal<Account | null>(null);
  readonly notice = signal("");
  readonly isAdmin = computed(
    () => this.me()?.grants.some((g) => g.role === "ADMIN") ?? false,
  );
  readonly roleNames = computed(() =>
    [...new Set(this.me()?.grants.map((g) => ROLE_LABELS[g.role]) ?? [])].join(
      " · ",
    ),
  );
  async initialize() {
    try {
      this.me.set(await this.api.request<Account>("/auth/me"));
    } catch {
      this.me.set(null);
    }
  }
  async login(username: string, password: string) {
    await this.api.request(
      "/auth/login",
      "POST",
      { username: username.trim().toLowerCase(), password },
      true,
    );
    this.notice.set("");
    this.me.set(await this.api.request<Account>("/auth/me"));
  }
  async logout() {
    await this.api.request("/auth/logout", "POST");
    this.me.set(null);
    this.notice.set("Sesión cerrada.");
  }
  clear(message: string) {
    this.me.set(null);
    this.notice.set(message);
  }
}
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService),
    router = inject(Router);
  return auth.me()
    ? auth.me()!.mustChange
      ? router.createUrlTree(["/clave"], {
          queryParams: { returnTo: state.url },
        })
      : true
    : router.createUrlTree(["/acceso"], {
        queryParams: { returnTo: state.url },
      });
};
export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService),
    router = inject(Router);
  if (!auth.me()) return router.createUrlTree(["/acceso"]);
  if (auth.me()!.mustChange) return router.createUrlTree(["/clave"]);
  return auth.isAdmin() ? true : router.createUrlTree(["/inicio"]);
};
export const passwordGuard: CanActivateFn = () =>
  inject(AuthService).me() ? true : inject(Router).createUrlTree(["/acceso"]);
