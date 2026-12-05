import { Component, inject, OnInit, signal } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { ActivatedRoute, Router, RouterLink } from "@angular/router";
import qrcode from "qrcode-generator";
import { ApiService, AuthService, Lab, errorText, peruDate } from "./core";
import { MessageComponent, ModalComponent, TitleComponent } from "./shared";
export const CATEGORIES: Record<string, string> = {
  COMPUTADORA: "Computadora",
  MONITOR: "Monitor",
  PROYECTOR: "Proyector",
  IMPRESORA: "Impresora",
  RED: "Red y comunicaciones",
  PERIFERICO: "Periférico",
  OTRO: "Otro",
};
export const STATES: Record<string, string> = {
  OPERATIVO: "Operativo",
  AVERIADO: "Averiado",
  MANTENIMIENTO: "En mantenimiento",
  BAJA: "Baja",
};
export interface Equipment {
  id: string;
  code: string;
  labId: string;
  name: string;
  category: string;
  brand: string;
  model: string;
  serial: string;
  patrimonial: string;
  position: string;
  notes: string;
  status: string;
  version: number;
  createdAt: string;
  updatedAt: string;
}
interface History {
  id: number;
  actor: string;
  action: string;
  reason: string;
  before: string | null;
  after: string;
  at: string;
}
@Component({
  selector: "app-equipment",
  standalone: true,
  imports: [FormsModule, RouterLink, MessageComponent, ModalComponent, TitleComponent],
  templateUrl: "./inventory.html",
})
export class EquipmentComponent implements OnInit {
  api = inject(ApiService);
  auth = inject(AuthService);
  route = inject(ActivatedRoute);
  router = inject(Router);
  labs = signal<Lab[]>([]);
  items = signal<Equipment[]>([]);
  total = signal(0);
  page = signal(0);
  loading = signal(true);
  error = signal("");
  notice = signal("");
  busy = signal(false);
  selected = signal<Equipment | null>(null);
  history = signal<History[]>([]);
  historyTotal = signal(0);
  historyPage = signal(0);
  detailLoading = signal(false);
  detailError = signal("");
  editor = signal(false);
  editing = signal<Equipment | null>(null);
  formError = signal("");
  qr = signal("");
  q = "";
  labId = "";
  status = "";
  categories = CATEGORIES;
  states = STATES;
  categoryKeys = Object.keys(CATEGORIES);
  stateKeys = Object.keys(STATES);
  date = peruDate;
  form = {
    labId: "",
    name: "",
    category: "COMPUTADORA",
    brand: "",
    model: "",
    serial: "",
    patrimonial: "",
    position: "",
    notes: "",
    status: "OPERATIVO",
    version: 0,
    reason: "",
  };
  async ngOnInit() {
    try {
      this.labs.set(await this.api.request<Lab[]>("/laboratories"));
      await this.load(0);
      const id = this.route.snapshot.queryParamMap.get("equipo");
      if (id) await this.open(id);
    } catch (e) {
      this.error.set(errorText(e));
      this.loading.set(false);
    }
  }
  writable(id: string) {
    return (
      this.auth.isAdmin() ||
      !!this.auth
        .me()
        ?.grants.some(
          (g) => g.labId === id && ["ENCARGADO", "TECNICO"].includes(g.role),
        )
    );
  }
  writableLabs() {
    return this.labs().filter((l) => l.active && this.writable(l.id));
  }
  canCreate() {
    return this.writableLabs().length > 0;
  }
  labName(id: string) {
    return this.labs().find((l) => l.id === id)?.name || "Laboratorio";
  }
  async load(page = 0) {
    this.loading.set(true);
    this.error.set("");
    try {
      let q = this.q.trim();
      if (q.startsWith("http")) {
        try {
          q =
            new URLSearchParams(new URL(q).hash.split("?")[1]).get("equipo") ||
            q;
        } catch {}
      }
      if (/^[0-9a-f]{8}-[0-9a-f-]{27}$/i.test(q)) {
        await this.open(q);
        q = "";
        this.q = "";
      }
      const params = new URLSearchParams({
        q: q.slice(0, 120),
        status: this.status,
        page: String(page),
      });
      if (this.labId) params.set("labId", this.labId);
      const r = await this.api.request<{ items: Equipment[]; total: number }>(
        "/inventory?" + params,
      );
      this.items.set(r.items);
      this.total.set(r.total);
      this.page.set(page);
    } catch (e) {
      this.error.set(errorText(e));
    } finally {
      this.loading.set(false);
    }
  }
  edit(e: Equipment | null) {
    this.selected.set(null);
    this.editing.set(e);
    this.form = e
      ? {
          labId: e.labId,
          name: e.name,
          category: e.category,
          brand: e.brand,
          model: e.model,
          serial: e.serial,
          patrimonial: e.patrimonial,
          position: e.position,
          notes: e.notes,
          status: e.status,
          version: e.version,
          reason: "",
        }
      : {
          labId: this.writableLabs()[0]?.id || "",
          name: "",
          category: "COMPUTADORA",
          brand: "",
          model: "",
          serial: "",
          patrimonial: "",
          position: "",
          notes: "",
          status: "OPERATIVO",
          version: 0,
          reason: "Registro inicial del equipo",
        };
    this.formError.set("");
    this.editor.set(true);
  }
  async save() {
    this.busy.set(true);
    this.formError.set("");
    try {
      const e = this.editing();
      const saved = await this.api.request<Equipment>(
        "/inventory" + (e ? "/" + e.id : ""),
        e ? "PUT" : "POST",
        this.form,
      );
      this.editor.set(false);
      this.notice.set(
        saved.code + " · " + (e ? "Cambios guardados" : "Equipo registrado"),
      );
      await this.load(this.page());
      await this.open(saved.id);
    } catch (e) {
      this.formError.set(errorText(e));
    } finally {
      this.busy.set(false);
    }
  }
  async open(id: string) {
    this.detailLoading.set(true);
    this.detailError.set("");
    this.history.set([]);
    try {
      const e = await this.api.request<Equipment>(
        "/inventory/" + encodeURIComponent(id),
      );
      this.selected.set(e);
      const qr = qrcode(0, "M");
      qr.addData(
        location.origin + location.pathname + "#/equipos?equipo=" + e.id,
      );
      qr.make();
      this.qr.set(qr.createDataURL(6, 24));
      await this.loadHistory(0);
    } catch (e) {
      this.error.set(errorText(e));
    } finally {
      this.detailLoading.set(false);
    }
  }
  async loadHistory(page: number) {
    const e = this.selected();
    if (!e) return;
    this.detailLoading.set(true);
    this.detailError.set("");
    try {
      const r = await this.api.request<{ items: History[]; total: number }>(
        "/inventory/" + e.id + "/history?page=" + page,
      );
      this.history.set(r.items);
      this.historyTotal.set(r.total);
      this.historyPage.set(page);
    } catch (e) {
      this.detailError.set(errorText(e));
    } finally {
      this.detailLoading.set(false);
    }
  }
  changes(h: History) {
    if (!h.before) return "Registro inicial";
    try {
      const before = JSON.parse(h.before),
        after = JSON.parse(h.after);
      const labels: Record<string, string> = {
        labId: "Laboratorio",
        name: "Nombre",
        category: "Categoría",
        brand: "Marca",
        model: "Modelo",
        serial: "Serie",
        patrimonial: "Patrimonio",
        position: "Ubicación / puesto",
        notes: "Observaciones",
        status: "Estado",
      };
      return (
        Object.keys(labels)
          .filter((k) => before[k] !== after[k])
          .map(
            (k) =>
              labels[k] +
              ": " +
              this.value(k, before[k]) +
              " → " +
              this.value(k, after[k]),
          )
          .join(" · ") || "Datos confirmados"
      );
    } catch {
      return "Actualización de ficha";
    }
  }
  value(k: string, v: string) {
    return k === "labId"
      ? this.labName(v)
      : k === "status"
        ? STATES[v]
        : k === "category"
          ? CATEGORIES[v]
          : v || "—";
  }
  close() {
    this.selected.set(null);
    void this.router.navigate([], {
      queryParams: { equipo: null },
      queryParamsHandling: "merge",
      replaceUrl: true,
    });
  }
}
@Component({
  selector: "app-laboratories",
  standalone: true,
  imports: [FormsModule, MessageComponent, ModalComponent, TitleComponent],
  templateUrl: "./laboratories.html",
})
export class LaboratoriesComponent implements OnInit {
  api = inject(ApiService);
  auth = inject(AuthService);
  labs = signal<Lab[]>([]);
  loading = signal(true);
  error = signal("");
  notice = signal("");
  editor = signal(false);
  editing = signal<Lab | null>(null);
  busy = signal(false);
  formError = signal("");
  form = {
    code: "",
    name: "",
    location: "",
    capacity: 0,
    active: true,
    version: 0,
  };
  async ngOnInit() {
    await this.load();
  }
  async load() {
    this.loading.set(true);
    this.error.set("");
    try {
      this.labs.set(await this.api.request<Lab[]>("/laboratories"));
    } catch (e) {
      this.error.set(errorText(e));
    } finally {
      this.loading.set(false);
    }
  }
  edit(l: Lab | null) {
    this.editing.set(l);
    this.form = l
      ? {
          code: l.code,
          name: l.name,
          location: l.location,
          capacity: l.capacity,
          active: l.active,
          version: l.version,
        }
      : {
          code: "",
          name: "",
          location: "",
          capacity: 0,
          active: true,
          version: 0,
        };
    this.formError.set("");
    this.editor.set(true);
  }
  async save() {
    this.busy.set(true);
    this.formError.set("");
    try {
      const l = this.editing();
      await this.api.request(
        "/laboratories" + (l ? "/" + l.id : ""),
        l ? "PUT" : "POST",
        this.form,
      );
      this.editor.set(false);
      this.notice.set("Laboratorio guardado.");
      await this.load();
    } catch (e) {
      this.formError.set(errorText(e));
    } finally {
      this.busy.set(false);
    }
  }
}
