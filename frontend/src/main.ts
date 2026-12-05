import { inject, provideAppInitializer } from "@angular/core";
import { bootstrapApplication } from "@angular/platform-browser";
import { provideHttpClient } from "@angular/common/http";
import { provideRouter, withHashLocation, Router } from "@angular/router";
import { AppComponent } from "./app/app";
import { AuthService, authGuard, adminGuard, passwordGuard } from "./app/core";
import { LoginComponent, InitialPasswordComponent } from "./app/access";
import { HomeComponent, AccountComponent } from "./app/workspace";
import { UsersComponent } from "./app/users";
import { EquipmentComponent, LaboratoriesComponent } from "./app/inventory";
import { AuditComponent } from "./app/audit";
import { IncidentsComponent, MaintenanceComponent } from "./app/service";
import { CalendarComponent } from "./app/calendar";
import { ReportsComponent } from "./app/reports";
import { PlansComponent } from "./app/plans";
bootstrapApplication(AppComponent, {
  providers: [
    provideHttpClient(),
    provideAppInitializer(() => inject(AuthService).initialize()),
    provideRouter(
      [
        {
          path: "acceso",
          component: LoginComponent,
          canActivate: [
            () => {
              const auth = inject(AuthService);
              return auth.me()
                ? inject(Router).createUrlTree([
                    auth.me()!.mustChange ? "/clave" : "/inicio",
                  ])
                : true;
            },
          ],
        },
        {
          path: "clave",
          component: InitialPasswordComponent,
          canActivate: [passwordGuard],
        },
        {
          path: "equipos",
          component: EquipmentComponent,
          canActivate: [authGuard],
        },
        { path: "incidencias", component: IncidentsComponent, canActivate: [authGuard] },
        { path: "mantenimiento", component: MaintenanceComponent, canActivate: [authGuard] },
        { path: "planes", component: PlansComponent, canActivate: [authGuard] },
        { path: "reservas", component: CalendarComponent, canActivate: [authGuard] },
        { path: "reportes", component: ReportsComponent, canActivate: [authGuard] },
        {
          path: "laboratorios",
          component: LaboratoriesComponent,
          canActivate: [authGuard],
        },
        { path: "inicio", component: HomeComponent, canActivate: [authGuard] },
        {
          path: "usuarios",
          component: UsersComponent,
          canActivate: [adminGuard],
        },
        {
          path: "auditoria",
          component: AuditComponent,
          canActivate: [adminGuard],
        },
        {
          path: "cuenta",
          component: AccountComponent,
          canActivate: [authGuard],
        },
        { path: "", redirectTo: "inicio", pathMatch: "full" },
        { path: "**", redirectTo: "inicio" },
      ],
      withHashLocation(),
    ),
  ],
}).catch(() => {
  const root = document.querySelector("app-root");
  if (root)
    root.textContent = "No se pudo iniciar SIGMALAB. Recargue la página.";
});
