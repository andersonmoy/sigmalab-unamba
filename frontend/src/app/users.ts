import {
  Component,
  inject,
  Input,
  OnInit,
  output,
  signal,
} from "@angular/core";
import { FormsModule } from "@angular/forms";
import {
  Account,
  ApiService,
  AuthService,
  errorText,
  Grant,
  Lab,
  peruDate,
  ROLE_LABELS,
} from "./core";
import { MessageComponent, ModalComponent, TitleComponent } from "./shared";

@Component({
  selector: "app-user-editor",
  standalone: true,
  imports: [FormsModule, MessageComponent, ModalComponent],
  templateUrl: "./user-editor.html",
})
export class UserEditorComponent implements OnInit {
  @Input() account: Account | null = null;
  @Input() labs: Lab[] = [];
  closed = output<void>();
  saved = output<void>();
  api = inject(ApiService);
  labels = ROLE_LABELS;
  roles = Object.keys(ROLE_LABELS);
  name = "";
  username = "";
  password = "";
  active = true;
  grants: Grant[] = [];
  busy = signal(false);
  error = signal("");
  ngOnInit() {
    this.name = this.account?.name || "";
    this.active = this.account?.active ?? true;
    this.grants = this.account
      ? this.account.grants.map((g) => ({ ...g }))
      : [{ role: "ESTUDIANTE", labId: this.labs[0]?.id || null }];
  }
  roleChanged(g: Grant) {
    g.labId = g.role === "ADMIN" ? null : this.labs[0]?.id || null;
  }
  addGrant() {
    this.grants.push({ role: "ESTUDIANTE", labId: this.labs[0]?.id || null });
  }
  removeGrant(i: number) {
    if (this.grants.length > 1) this.grants.splice(i, 1);
  }
  async submit() {
    this.error.set("");
    this.busy.set(true);
    try {
      const data = this.account
        ? {
            name: this.name,
            active: this.active,
            version: this.account.version,
            grants: this.grants,
          }
        : {
            name: this.name,
            username: this.username.trim().toLowerCase(),
            password: this.password,
            grants: this.grants,
          };
      await this.api.request(
        this.account ? "/admin/users/" + this.account.id : "/admin/users",
        this.account ? "PUT" : "POST",
        data,
      );
      this.password = "";
      this.saved.emit();
    } catch (e) {
      this.error.set(errorText(e));
    } finally {
      this.busy.set(false);
    }
  }
}
@Component({
  selector: "app-users",
  standalone: true,
  imports: [
    FormsModule,
    MessageComponent,
    ModalComponent,
    TitleComponent,
    UserEditorComponent,
  ],
  templateUrl: "./users.html",
})
export class UsersComponent implements OnInit {
  api = inject(ApiService);
  auth = inject(AuthService);
  users = signal<Account[]>([]);
  labs = signal<Lab[]>([]);
  filter = "";
  labels = ROLE_LABELS;
  loading = signal(true);
  error = signal("");
  notice = signal("");
  editor = signal(false);
  editing = signal<Account | null>(null);
  reset = signal<Account | null>(null);
  code = signal<{ code: string; expiresAt: string; username: string } | null>(
    null,
  );
  busy = signal(false);
  resetError = signal("");
  date = peruDate;
  async ngOnInit() {
    await this.load();
  }
  async load() {
    this.loading.set(true);
    this.error.set("");
    try {
      this.users.set(await this.api.request<Account[]>("/admin/users"));
      this.labs.set(await this.api.request<Lab[]>("/laboratories"));
    } catch (e) {
      this.error.set(errorText(e));
    } finally {
      this.loading.set(false);
    }
  }
  filtered() {
    return this.users().filter((u) =>
      (u.username + " " + u.name)
        .toLowerCase()
        .includes(this.filter.toLowerCase()),
    );
  }
  scope(g: Grant) {
    return g.labId
      ? this.labs().find((l) => l.id === g.labId)?.code || "Laboratorio"
      : "Global";
  }
  edit(a: Account | null) {
    this.editing.set(a);
    this.editor.set(true);
  }
  async saved() {
    this.editor.set(false);
    this.notice.set(
      "Cuenta guardada. Los cambios revocan las sesiones anteriores.",
    );
    await this.load();
  }
  confirmReset(a: Account) {
    this.reset.set(a);
    this.resetError.set("");
  }
  async issue() {
    const a = this.reset();
    if (!a) return;
    this.busy.set(true);
    this.resetError.set("");
    try {
      const code = await this.api.request<{
        code: string;
        expiresAt: string;
        username: string;
      }>("/admin/users/" + a.id + "/reset-access", "POST");
      this.code.set(code);
      this.reset.set(null);
      if (a.id !== this.auth.me()?.id) await this.load();
    } catch (e) {
      this.resetError.set(errorText(e));
    } finally {
      this.busy.set(false);
    }
  }
  async closeCode() {
    this.code.set(null);
    await this.load();
  }
}
