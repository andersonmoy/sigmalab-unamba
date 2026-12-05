import { Component, inject, OnInit, signal } from "@angular/core";
import { RouterLink } from "@angular/router";
import {
  Account,
  ApiService,
  AuthService,
  errorText,
  Lab,
  ROLE_LABELS,
} from "./core";
import { IconComponent, MessageComponent, TitleComponent } from "./shared";
import { PasswordFormComponent } from "./access";

@Component({
  selector: "app-home",
  standalone: true,
  imports: [RouterLink, IconComponent, MessageComponent, TitleComponent],
  templateUrl: "./home.html",
})
export class HomeComponent implements OnInit {
  auth = inject(AuthService);
  api = inject(ApiService);
  labs = signal<Lab[]>([]);
  users = signal<Account[]>([]);
  inventory = signal<{ total: number; counts: Record<string, number> }>({
    total: 0,
    counts: { OPERATIVO: 0, AVERIADO: 0, MANTENIMIENTO: 0, BAJA: 0 },
  });
  service = signal({ openIncidents: 0, activeOrders: 0 });
  calendar = signal({ pending: 0, upcoming: 0 });
  loading = signal(true);
  error = signal("");
  async ngOnInit() {
    try {
      this.labs.set(await this.api.request<Lab[]>("/laboratories"));
      this.inventory.set(
        await this.api.request<{
          total: number;
          counts: Record<string, number>;
        }>("/inventory/summary"),
      );
      this.service.set(await this.api.request<{openIncidents:number;activeOrders:number}>("/service/summary"));
      this.calendar.set(await this.api.request<{pending:number;upcoming:number}>("/calendar/summary"));
      if (this.auth.isAdmin())
        this.users.set(await this.api.request<Account[]>("/admin/users"));
    } catch (e) {
      this.error.set(errorText(e));
    } finally {
      this.loading.set(false);
    }
  }
  activeCount() {
    return this.users().filter((u) => u.active).length;
  }
  pendingCount() {
    return this.users().filter((u) => u.active && u.mustChange).length;
  }
  canReport() { return this.auth.isAdmin() || !!this.auth.me()?.grants.some(g=>g.role==="ENCARGADO"); }
}
@Component({
  selector: "app-account",
  standalone: true,
  imports: [TitleComponent, PasswordFormComponent, MessageComponent],
  template: `<app-title
      label="PREFERENCIAS"
      title="Mi cuenta"
      subtitle="Tu identidad y acceso a SIGMALAB."
    /><app-message [text]="error()" />
    <div class="account-grid">
      <section class="panel">
        <h2>{{ auth.me()?.name }}</h2>
        <p class="muted">{{ "@" + auth.me()?.username }}</p>
        <h3>Permisos asignados</h3>
        @for (g of auth.me()?.grants; track $index) {
          <div class="grant-row">
            <span class="badge cyan">{{ labels[g.role] }}</span
            ><span>{{ scope(g.labId) }}</span>
          </div>
        }
      </section>
      <section class="panel">
        <h2>Cambiar clave</h2>
        <p class="muted">Se cerrarán tus sesiones para proteger el acceso.</p>
        <app-password-form />
      </section>
    </div>`,
})
export class AccountComponent implements OnInit {
  auth = inject(AuthService);
  api = inject(ApiService);
  labs = signal<Lab[]>([]);
  labels = ROLE_LABELS;
  error = signal("");
  async ngOnInit() {
    try {
      this.labs.set(await this.api.request<Lab[]>("/laboratories"));
    } catch (e) {
      this.error.set(errorText(e));
    }
  }
  scope(id: string | null) {
    return id
      ? this.labs().find((l) => l.id === id)?.name || "Laboratorio asignado"
      : "Administración global";
  }
}
