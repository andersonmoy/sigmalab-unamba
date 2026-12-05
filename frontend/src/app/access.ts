import { Component, inject, signal } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { Router, ActivatedRoute } from "@angular/router";
import { ApiService, AuthService, errorText } from "./core";
import { IconComponent, MessageComponent } from "./shared";

@Component({
  selector: "app-login",
  standalone: true,
  imports: [FormsModule, IconComponent, MessageComponent],
  templateUrl: "./login.html",
})
export class LoginComponent {
  auth = inject(AuthService);
  api = inject(ApiService);
  router = inject(Router);
  route = inject(ActivatedRoute);
  recover = signal(false);
  error = signal("");
  success = signal("");
  busy = signal(false);
  username = "";
  password = "";
  code = "";
  newPassword = "";
  confirm = "";
  async submit() {
    this.busy.set(true);
    this.error.set("");
    try {
      if (this.recover()) {
        if (this.newPassword !== this.confirm)
          throw Error("Las claves no coinciden.");
        await this.api.request("/auth/redeem-reset", "POST", {
          code: this.code,
          newPassword: this.newPassword,
        });
        this.recover.set(false);
        this.code = "";
        this.newPassword = "";
        this.confirm = "";
        this.success.set("Acceso recuperado. Ingrese con su nueva clave.");
      } else {
        await this.auth.login(this.username, this.password);
        this.password = "";
        const target =
          this.route.snapshot.queryParamMap.get("returnTo") || "/inicio";
        const safeTarget = /^\/equipos\?equipo=[0-9a-f-]{36}$/i.test(target)
          ? target
          : "/inicio";
        if (this.auth.me()?.mustChange)
          await this.router.navigate(["/clave"], {
            queryParams: { returnTo: safeTarget },
          });
        else await this.router.navigateByUrl(safeTarget);
      }
    } catch (e) {
      this.error.set(errorText(e));
    } finally {
      this.busy.set(false);
    }
  }
  toggle() {
    this.recover.update((x) => !x);
    this.error.set("");
    this.success.set("");
    this.auth.notice.set("");
  }
}
@Component({
  selector: "app-password-form",
  standalone: true,
  imports: [FormsModule, MessageComponent],
  template: `<form #f="ngForm" (ngSubmit)="submit()">
    <app-message [text]="error()" /><label for="current">Clave actual</label
    ><input
      id="current"
      name="current"
      type="password"
      [(ngModel)]="current"
      required
      autocomplete="current-password"
    /><label for="new">Nueva clave</label
    ><input
      id="new"
      name="new"
      type="password"
      [(ngModel)]="next"
      required
      minlength="12"
      maxlength="72"
      autocomplete="new-password"
    /><small class="helper"
      >Mínimo 12 caracteres. Evita datos personales y claves de otros
      servicios.</small
    ><label for="confirm-password">Repite la nueva clave</label
    ><input
      id="confirm-password"
      name="confirm"
      type="password"
      [(ngModel)]="confirm"
      required
      minlength="12"
      maxlength="72"
      autocomplete="new-password"
    /><button class="primary wide" [disabled]="busy() || f.invalid">
      {{ busy() ? "Guardando…" : "Guardar nueva clave" }}
    </button>
  </form>`,
})
export class PasswordFormComponent {
  auth = inject(AuthService);
  api = inject(ApiService);
  router = inject(Router);
  route = inject(ActivatedRoute);
  current = "";
  next = "";
  confirm = "";
  busy = signal(false);
  error = signal("");
  async submit() {
    this.busy.set(true);
    this.error.set("");
    try {
      if (this.next !== this.confirm) throw Error("Las claves no coinciden.");
      await this.api.request("/auth/change-password", "POST", {
        currentPassword: this.current,
        newPassword: this.next,
      });
      this.current = "";
      this.next = "";
      this.confirm = "";
      this.auth.clear("Clave actualizada. Ingrese con su nueva clave.");
      await this.router.navigate(["/acceso"], {
        queryParams: {
          returnTo: this.route.snapshot.queryParamMap.get("returnTo"),
        },
      });
    } catch (e) {
      this.error.set(errorText(e));
    } finally {
      this.busy.set(false);
    }
  }
}
@Component({
  selector: "app-initial-password",
  standalone: true,
  imports: [IconComponent, PasswordFormComponent, MessageComponent],
  template: `<div class="setup-screen">
    <div class="brand">
      <app-icon kind="chip" /><strong>SIGMALAB <span>UNAMBA</span></strong>
    </div>
    <section class="panel narrow">
      <span class="eyebrow">Protege tu cuenta</span>
      <h1>Tu primera clave</h1>
      <p>
        Hola, {{ auth.me()?.name }}. Cambia la clave inicial para continuar.
        Después volverás a iniciar sesión.
      </p>
      <app-password-form /><app-message [text]="error()" /><button
        class="text-button"
        (click)="logout()"
      >
        Cerrar sesión
      </button>
    </section>
  </div>`,
})
export class InitialPasswordComponent {
  auth = inject(AuthService);
  router = inject(Router);
  route = inject(ActivatedRoute);
  error = signal("");
  async logout() {
    try {
      await this.auth.logout();
      await this.router.navigate(["/acceso"], {
        queryParams: {
          returnTo: this.route.snapshot.queryParamMap.get("returnTo"),
        },
      });
    } catch (e) {
      this.error.set(errorText(e));
    }
  }
}
