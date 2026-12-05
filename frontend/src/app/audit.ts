import { Component, inject, OnInit, signal } from "@angular/core";
import { ACTION_LABELS, ApiService, Audit, errorText, peruDate } from "./core";
import { MessageComponent, TitleComponent } from "./shared";
@Component({
  selector: "app-audit",
  standalone: true,
  imports: [MessageComponent, TitleComponent],
  template: `<app-title
      label="TRAZABILIDAD"
      title="Registro de auditoría"
      subtitle="Eventos de acceso y cambios de cuentas. Solo consulta."
    /><app-message [text]="error()" />
    <section class="panel">
      <div class="toolbar">
        <h2>Actividad del sistema</h2>
        <span class="muted">Hora de Perú</span>
      </div>
      @if (loading()) {
        <p role="status">Cargando actividad…</p>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Fecha y hora</th>
                <th>Actor</th>
                <th>Acción</th>
                <th>Referencia</th>
              </tr>
            </thead>
            <tbody>
              @for (r of rows(); track r.id) {
                <tr>
                  <td>{{ date(r.at) }}</td>
                  <td>{{ r.actor }}</td>
                  <td>{{ labels[r.action] || r.action }}</td>
                  <td class="audit-target">
                    {{ r.target }}
                    <details>
                      <summary>Detalle</summary>
                      {{ r.detail || "Sin datos adicionales." }}
                    </details>
                  </td>
                </tr>
              }
            </tbody>
          </table>
          @if (!rows().length) {
            <p class="empty">No hay más eventos en esta página.</p>
          }
        </div>
      }
      <div class="pagination">
        <button
          [disabled]="page() === 0 || loading()"
          (click)="load(page() - 1)"
        >
          Anterior</button
        ><span>Página {{ page() + 1 }}</span
        ><button
          [disabled]="rows().length < 50 || loading()"
          (click)="load(page() + 1)"
        >
          Siguiente
        </button>
      </div>
    </section>`,
})
export class AuditComponent implements OnInit {
  api = inject(ApiService);
  page = signal(0);
  rows = signal<Audit[]>([]);
  loading = signal(true);
  error = signal("");
  labels = ACTION_LABELS;
  date = peruDate;
  async ngOnInit() {
    await this.load(0);
  }
  async load(page: number) {
    this.loading.set(true);
    this.error.set("");
    try {
      this.rows.set(
        await this.api.request<Audit[]>("/admin/audit?page=" + page),
      );
      this.page.set(page);
    } catch (e) {
      this.error.set(errorText(e));
    } finally {
      this.loading.set(false);
    }
  }
}
