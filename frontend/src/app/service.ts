import { Component, inject, OnInit, signal } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { ActivatedRoute, RouterLink } from "@angular/router";
import { ApiService, AuthService, Lab, errorText, peruDate } from "./core";
import { Equipment } from "./inventory";
import { MessageComponent, ModalComponent, TitleComponent } from "./shared";

interface Page<T> { items: T[]; total: number; page: number }
interface Technician { id: string; display_name: string }
interface Event { id: number; actor: string; action: string; note: string; old_status: string | null; new_status: string; at: string }
export interface Incident {
  id: string; code: string; lab_id: string; equipment_id: string; equipment_code?: string;
  equipment_name?: string; reporter_id: string; assigned_id: string | null;
  title: string; description: string; priority: string; status: string;
  diagnosis: string; resolution: string; version: number; created_at: string;
}
export interface Order {
  id: string; code: string; lab_id: string; equipment_id: string; equipment_code?: string;
  equipment_name?: string; incident_id: string | null; assigned_id: string | null;
  kind: string; status: string; scheduled_for: string; checklist: string;
  work_done: string; result: string; version: number; created_at: string;
  total_cost?: number;
}
interface Cost { id: number; kind: string; concept: string; quantity: number; unit_price: number; total: number; actor: string; at: string }
export const INCIDENT_STATES: Record<string, string> = {
  NUEVA: "Nueva", ASIGNADA: "Asignada", EN_ATENCION: "En atención",
  EN_ESPERA: "En espera", RESUELTA: "Resuelta", CERRADA: "Cerrada", CANCELADA: "Cancelada",
};
export const ORDER_STATES: Record<string, string> = {
  PROGRAMADA: "Programada", EN_EJECUCION: "En ejecución", FINALIZADA: "Finalizada",
  VERIFICADA: "Verificada", CANCELADA: "Cancelada",
};
const FLOW: Record<string, string[]> = {
  NUEVA: ["ASIGNADA", "CANCELADA", "RESUELTA"],
  ASIGNADA: ["EN_ATENCION", "CANCELADA"], EN_ATENCION: ["EN_ESPERA", "RESUELTA"],
  EN_ESPERA: ["EN_ATENCION"], RESUELTA: ["CERRADA", "ASIGNADA"], CERRADA: ["ASIGNADA"],
};
const ORDER_FLOW: Record<string, string[]> = {
  PROGRAMADA: ["EN_EJECUCION", "CANCELADA"], EN_EJECUCION: ["FINALIZADA", "CANCELADA"],
  FINALIZADA: ["VERIFICADA", "EN_EJECUCION"],
};

@Component({ selector: "app-incidents", standalone: true,
  imports: [FormsModule, RouterLink, MessageComponent, ModalComponent, TitleComponent],
  templateUrl: "./incidents.html" })
export class IncidentsComponent implements OnInit {
  api = inject(ApiService); auth = inject(AuthService); route = inject(ActivatedRoute);
  labs = signal<Lab[]>([]); equipment = signal<Equipment[]>([]); technicians = signal<Technician[]>([]);
  items = signal<Incident[]>([]); total = signal(0); page = signal(0);
  loading = signal(true); busy = signal(false); error = signal(""); notice = signal(""); formError = signal("");
  editor = signal(false); selected = signal<Incident | null>(null); events = signal<Event[]>([]);
  status = ""; labId = ""; equipmentQuery = ""; date = peruDate;
  states = INCIDENT_STATES; stateKeys = Object.keys(INCIDENT_STATES);
  reportForm = { equipmentId: "", title: "", description: "" };
  changeForm = { status: "", version: 0, note: "", priority: "MEDIA", assignedId: "", diagnosis: "", resolution: "" };
  async ngOnInit() {
    try {
      this.labs.set(await this.api.request<Lab[]>("/laboratories"));
      await this.load();
      const id = this.route.snapshot.queryParamMap.get("equipo");
      if (id) { this.reportForm.equipmentId = id; await this.searchEquipment(id); this.editor.set(true); }
    } catch (e) { this.error.set(errorText(e)); this.loading.set(false); }
  }
  labName(id: string) { return this.labs().find(x => x.id === id)?.name || "Laboratorio"; }
  canCoordinate(id: string) { return this.auth.isAdmin() || !!this.auth.me()?.grants.some(g => g.labId === id && g.role === "ENCARGADO"); }
  canWork(i: Incident) { return this.auth.isAdmin() || (i.assigned_id === this.auth.me()?.id && !!this.auth.me()?.grants.some(g => g.labId === i.lab_id && g.role === "TECNICO")); }
  options(i: Incident) { return (FLOW[i.status] || []).filter(s =>
    ["ASIGNADA", "CANCELADA", "CERRADA"].includes(s) || (i.status === "NUEVA" && s === "RESUELTA")
      ? this.canCoordinate(i.lab_id) : this.canWork(i)); }
  async load(page = 0) {
    this.loading.set(true); this.error.set("");
    try {
      const q = new URLSearchParams({ page: String(page), status: this.status });
      if (this.labId) q.set("labId", this.labId);
      const r = await this.api.request<Page<Incident>>("/incidents?" + q);
      this.items.set(r.items); this.total.set(r.total); this.page.set(page);
    } catch (e) { this.error.set(errorText(e)); }
    finally { this.loading.set(false); }
  }
  async searchEquipment(query = this.equipmentQuery) {
    try {
      if (/^[0-9a-f]{8}-[0-9a-f-]{27}$/i.test(query)) {
        this.equipment.set([await this.api.request<Equipment>("/inventory/" + query)]);
        return;
      }
      const r = await this.api.request<Page<Equipment>>("/inventory?q=" + encodeURIComponent(query.trim().slice(0,120)));
      this.equipment.set(r.items);
      if (query && !r.items.length) this.formError.set("No se encontró un equipo accesible.");
    } catch (e) { this.formError.set(errorText(e)); }
  }
  async newReport() {
    this.selected.set(null); this.formError.set(""); this.equipmentQuery = "";
    this.reportForm = { equipmentId: "", title: "", description: "" };
    await this.searchEquipment(); this.editor.set(true);
  }
  async report() {
    this.busy.set(true); this.formError.set("");
    try {
      const i = await this.api.request<Incident>("/incidents", "POST", this.reportForm);
      this.editor.set(false); this.notice.set(i.code + " · Incidencia registrada");
      await this.load(0); await this.open(i.id);
    } catch (e) { this.formError.set(errorText(e)); }
    finally { this.busy.set(false); }
  }
  async open(id: string) {
    this.error.set(""); this.formError.set("");
    try {
      const r = await this.api.request<{ item: Incident; events: Event[] }>("/incidents/" + id);
      this.selected.set(r.item); this.events.set(r.events);
      this.changeForm = { status: "", version: r.item.version, note: "", priority: r.item.priority,
        assignedId: r.item.assigned_id || "", diagnosis: r.item.diagnosis, resolution: r.item.resolution };
      if (this.canCoordinate(r.item.lab_id))
        this.technicians.set(await this.api.request<Technician[]>("/technicians?labId=" + r.item.lab_id));
    } catch (e) { this.error.set(errorText(e)); }
  }
  async transition() {
    const i = this.selected(); if (!i) return;
    this.busy.set(true); this.formError.set("");
    try {
      await this.api.request("/incidents/" + i.id + "/transition", "POST", {
        ...this.changeForm, assignedId: this.changeForm.assignedId || null,
      });
      this.notice.set("Incidencia actualizada"); await this.open(i.id); await this.load(this.page());
    } catch (e) { this.formError.set(errorText(e)); }
    finally { this.busy.set(false); }
  }
}

@Component({ selector: "app-maintenance", standalone: true,
  imports: [FormsModule, RouterLink, MessageComponent, ModalComponent, TitleComponent],
  templateUrl: "./maintenance.html" })
export class MaintenanceComponent implements OnInit {
  api = inject(ApiService); auth = inject(AuthService); route = inject(ActivatedRoute);
  labs = signal<Lab[]>([]); equipment = signal<Equipment[]>([]); technicians = signal<Technician[]>([]);
  items = signal<Order[]>([]); total = signal(0); page = signal(0);
  loading = signal(true); busy = signal(false); error = signal(""); notice = signal(""); formError = signal("");
  editor = signal(false); selected = signal<Order | null>(null); events = signal<Event[]>([]); costs = signal<Cost[]>([]);
  status = ""; labId = ""; equipmentQuery = ""; date = peruDate;
  states = ORDER_STATES; stateKeys = Object.keys(ORDER_STATES);
  orderForm = { equipmentId: "", kind: "PREVENTIVA", incidentId: "", assignedId: "", scheduledFor: "", checklist: "", reason: "" };
  changeForm = { status: "", version: 0, note: "", workDone: "", result: "" };
  costForm = { kind: "REPUESTO", concept: "", quantity: 1, unitPrice: 0, version: 0 };
  async ngOnInit() {
    try {
      this.labs.set(await this.api.request<Lab[]>("/laboratories")); await this.load();
      const id = this.route.snapshot.queryParamMap.get("equipo");
      const inc = this.route.snapshot.queryParamMap.get("incidencia");
      if (id) { await this.newOrder(); this.orderForm.equipmentId = id;
        this.orderForm.incidentId = inc || ""; this.orderForm.kind = inc ? "CORRECTIVA" : "PREVENTIVA";
        await this.searchEquipment(id); await this.loadTechnicians(); }
    } catch (e) { this.error.set(errorText(e)); this.loading.set(false); }
  }
  labName(id: string) { return this.labs().find(x => x.id === id)?.name || "Laboratorio"; }
  canCoordinate(id: string) { return this.auth.isAdmin() || !!this.auth.me()?.grants.some(g => g.labId === id && g.role === "ENCARGADO"); }
  canWork(o: Order) { return this.auth.isAdmin() || (o.assigned_id === this.auth.me()?.id && !!this.auth.me()?.grants.some(g => g.labId === o.lab_id && g.role === "TECNICO")); }
  canCreate() { return this.auth.isAdmin() || this.labs().some(l => this.canCoordinate(l.id)); }
  options(o: Order) { return (ORDER_FLOW[o.status] || []).filter(s =>
    ["CANCELADA", "VERIFICADA"].includes(s) || (o.status === "FINALIZADA" && s === "EN_EJECUCION")
      ? this.canCoordinate(o.lab_id) : this.canWork(o)); }
  async load(page = 0) {
    this.loading.set(true); this.error.set("");
    try {
      const q = new URLSearchParams({ page: String(page), status: this.status });
      if (this.labId) q.set("labId", this.labId);
      const r = await this.api.request<Page<Order>>("/maintenance?" + q);
      this.items.set(r.items); this.total.set(r.total); this.page.set(page);
    } catch (e) { this.error.set(errorText(e)); }
    finally { this.loading.set(false); }
  }
  async searchEquipment(query = this.equipmentQuery) {
    this.formError.set("");
    try {
      if (/^[0-9a-f]{8}-[0-9a-f-]{27}$/i.test(query)) {
        const e = await this.api.request<Equipment>("/inventory/" + query);
        this.equipment.set(this.canCoordinate(e.labId) && e.status !== "BAJA" ? [e] : []);
        return;
      }
      const r = await this.api.request<Page<Equipment>>("/inventory?q=" + encodeURIComponent(query.trim().slice(0,120)));
      this.equipment.set(r.items.filter(e => this.canCoordinate(e.labId) && e.status !== "BAJA"));
    } catch (e) { this.formError.set(errorText(e)); }
  }
  async loadTechnicians() {
    const e = this.equipment().find(x => x.id === this.orderForm.equipmentId);
    this.technicians.set(e ? await this.api.request<Technician[]>("/technicians?labId=" + e.labId) : []);
  }
  async newOrder() {
    this.selected.set(null);
    this.orderForm = { equipmentId: "", kind: "PREVENTIVA", incidentId: "", assignedId: "",
      scheduledFor: new Date().toLocaleDateString("en-CA", {timeZone:"America/Lima"}), checklist: "", reason: "" };
    this.equipmentQuery = ""; await this.searchEquipment(); this.editor.set(true);
  }
  async create() {
    this.busy.set(true); this.formError.set("");
    try {
      const o = await this.api.request<Order>("/maintenance", "POST", {
        ...this.orderForm, assignedId: this.orderForm.assignedId || null,
        incidentId: this.orderForm.kind === "CORRECTIVA" ? this.orderForm.incidentId || null : null,
      });
      this.editor.set(false); this.notice.set(o.code + " · Orden creada"); await this.load(0); await this.open(o.id);
    } catch (e) { this.formError.set(errorText(e)); }
    finally { this.busy.set(false); }
  }
  async open(id: string) {
    this.error.set(""); this.formError.set("");
    try { const r = await this.api.request<{item:Order;events:Event[];costs:Cost[]}>("/maintenance/"+id);
      this.selected.set(r.item); this.events.set(r.events); this.costs.set(r.costs);
      this.changeForm = { status: "", version: r.item.version, note: "", workDone: r.item.work_done, result: r.item.result };
      this.costForm = { kind: "REPUESTO", concept: "", quantity: 1, unitPrice: 0, version: r.item.version };
    } catch(e) { this.error.set(errorText(e)); }
  }
  async transition() {
    const o=this.selected(); if(!o) return; this.busy.set(true); this.formError.set("");
    try { await this.api.request("/maintenance/"+o.id+"/transition","POST",this.changeForm);
      this.notice.set("Orden actualizada"); await this.open(o.id); await this.load(this.page());
    } catch(e) { this.formError.set(errorText(e)); }
    finally { this.busy.set(false); }
  }
  async addCost() {
    const o=this.selected(); if(!o) return; this.busy.set(true); this.formError.set("");
    try { await this.api.request("/maintenance/"+o.id+"/costs","POST",this.costForm);
      this.notice.set("Costo registrado"); await this.open(o.id); await this.load(this.page());
    } catch(e) { this.formError.set(errorText(e)); }
    finally { this.busy.set(false); }
  }
  totalCost() { return this.costs().reduce((n,c)=>n+Number(c.total),0); }
}
