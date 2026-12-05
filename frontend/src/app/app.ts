import { Component, effect, inject, signal, untracked } from "@angular/core";
import {
  Router,
  RouterLink,
  RouterLinkActive,
  RouterOutlet,
} from "@angular/router";
import { ApiService, AuthService, errorText } from "./core";
import { IconComponent, MessageComponent } from "./shared";
@Component({
  selector: "app-root",
  standalone: true,
  imports: [
    RouterLink,
    RouterLinkActive,
    RouterOutlet,
    IconComponent,
    MessageComponent,
  ],
  templateUrl: "./app.html",
})
export class AppComponent {
  auth = inject(AuthService);
  api = inject(ApiService);
  router = inject(Router);
  busy = signal(false);
  error = signal("");
  canReport() { return this.auth.isAdmin() || !!this.auth.me()?.grants.some(g=>g.role==="ENCARGADO"); }
  constructor() {
    effect(() => {
      const expired = this.api.expired();
      untracked(() => {
        if (expired && this.auth.me()) {
          this.auth.clear(
            "La sesión terminó o cambió la cuenta. Ingrese nuevamente.",
          );
          void this.router.navigateByUrl("/acceso");
        }
      });
    });
  }
  async logout() {
    this.busy.set(true);
    this.error.set("");
    try {
      await this.auth.logout();
      await this.router.navigateByUrl("/acceso");
    } catch (e) {
      this.error.set(errorText(e));
    } finally {
      this.busy.set(false);
    }
  }
}
