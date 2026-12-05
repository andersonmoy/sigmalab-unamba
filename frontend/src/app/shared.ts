import {
  AfterViewInit,
  Component,
  ElementRef,
  Input,
  OnDestroy,
  output,
  ViewChild,
} from "@angular/core";
@Component({
  selector: "app-icon",
  standalone: true,
  template: `<svg
    width="22"
    height="22"
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    stroke-width="1.5"
    aria-hidden="true"
  >
    @switch (kind) {
      @case ("chip") {
        <rect x="6" y="6" width="12" height="12" rx="2" />
        <path d="M9 2v4M15 2v4M9 18v4M15 18v4M2 9h4M2 15h4M18 9h4M18 15h4" />
        <rect x="10" y="10" width="4" height="4" />
      }
      @case ("shield") {
        <path d="m12 3 8 3v6c0 5-8 9-8 9s-8-4-8-9V6Z" />
        <path d="m8 12 3 3 5-6" />
      }
      @case ("users") {
        <circle cx="9" cy="8" r="3" />
        <path
          d="M3 21v-3a6 6 0 0 1 12 0v3M17 5a3 3 0 0 1 0 6M18 15a5 5 0 0 1 3 4v2"
        />
      }
      @case ("exit") {
        <path d="M10 3H4v18h6M10 12h11M17 8l4 4-4 4" />
      }
      @case ("log") {
        <path d="M7 3h12v18H5V5M8 8h8M8 12h8M8 16h5" />
      }
      @default {
        <rect x="3" y="3" width="7" height="7" rx="1" />
        <rect x="14" y="3" width="7" height="7" rx="1" />
        <rect x="3" y="14" width="7" height="7" rx="1" />
        <rect x="14" y="14" width="7" height="7" rx="1" />
      }
    }
  </svg>`,
})
export class IconComponent {
  @Input() kind = "grid";
}
@Component({
  selector: "app-message",
  standalone: true,
  template: `@if (text) {
    <div
      class="message"
      [class.success]="success"
      [attr.role]="success ? 'status' : 'alert'"
    >
      {{ text }}
    </div>
  }`,
})
export class MessageComponent {
  @Input() text = "";
  @Input() success = false;
}
@Component({
  selector: "app-title",
  standalone: true,
  template: `<div class="page-title">
    @if(label){<span class="eyebrow">{{ label }}</span>}
    <h1>{{ title }}</h1>
    @if(subtitle){<p>{{ subtitle }}</p>}
  </div>`,
})
export class TitleComponent {
  @Input() label = "";
  @Input() title = "";
  @Input() subtitle = "";
}
@Component({
  selector: "app-modal",
  standalone: true,
  template: `<dialog
    #dialog
    (cancel)="onCancel($event)"
    aria-labelledby="modal-title"
  >
    <div class="dialog-title">
      <h2 id="modal-title">{{ title }}</h2>
      <button
        (click)="closed.emit()"
        [disabled]="busy"
        aria-label="Cerrar diálogo"
        class="icon-button"
      >
        ×
      </button>
    </div>
    <ng-content />
  </dialog>`,
})
export class ModalComponent implements AfterViewInit, OnDestroy {
  @Input() title = "";
  @Input() busy = false;
  closed = output<void>();
  @ViewChild("dialog") dialog!: ElementRef<HTMLDialogElement>;
  ngAfterViewInit() {
    this.dialog.nativeElement.showModal();
  }
  ngOnDestroy() {
    this.dialog.nativeElement.close();
  }
  onCancel(e: Event) {
    e.preventDefault();
    if (!this.busy) this.closed.emit();
  }
}
