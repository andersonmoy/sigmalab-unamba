import { Component, inject, OnInit, signal } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { ApiService, AuthService, Lab, errorText, peruDate } from "./core";
import { MessageComponent, ModalComponent, TitleComponent } from "./shared";

interface Reservation {
  id: string; code: string; lab_id: string; requester_id: string | null;
  activity: string; starts_at: string; ends_at: string; attendees: number;
  notes: string; status: string; decision_reason?: string; version: number;
}
interface Block { id: string; lab_id: string; starts_at: string; ends_at: string; active: boolean; version: number }
interface Event { id: number; actor: string; old_status: string | null; new_status: string; reason: string; at: string }
interface Hour { weekday: number; opens: string; closes: string }
interface Day { weekday: number; name: string; enabled: boolean; opens: string; closes: string }
const STATES: Record<string,string> = {
  SOLICITADA: "Solicitada", APROBADA: "Aprobada", RECHAZADA: "Rechazada", CANCELADA: "Cancelada",
};

@Component({selector:"app-calendar",standalone:true,
  imports:[FormsModule,MessageComponent,ModalComponent,TitleComponent],templateUrl:"./calendar.html"})
export class CalendarComponent implements OnInit {
  api=inject(ApiService);auth=inject(AuthService);
  labs=signal<Lab[]>([]);items=signal<Reservation[]>([]);blocks=signal<Block[]>([]);
  hours=signal<Hour[]>([]);events=signal<Event[]>([]);selected=signal<Reservation|null>(null);
  total=signal(0);page=signal(0);loading=signal(true);busy=signal(false);
  error=signal("");notice=signal("");formError=signal("");
  bookingEditor=signal(false);blockEditor=signal(false);hoursEditor=signal(false);
  blockCancel=signal<Block|null>(null);cancelReason="";
  labId="";date=peruDate;states=STATES;
  form={labId:"",activity:"",startsLocal:"",endsLocal:"",attendees:1,notes:"",direct:false,reason:""};
  blockForm={startsLocal:"",endsLocal:"",reason:"",emergency:false};
  decision={action:"",reason:""};
  days=signal<Day[]>([]);
  async ngOnInit(){
    try{this.labs.set(await this.api.request<Lab[]>("/laboratories"));
      this.labId=this.labs().find(l=>l.active)?.id||this.labs()[0]?.id||"";
      await this.refresh();
    }catch(e){this.error.set(errorText(e));this.loading.set(false);}
  }
  canCoordinate(id:string){return this.auth.isAdmin()||!!this.auth.me()?.grants.some(g=>g.labId===id&&g.role==="ENCARGADO");}
  canRequest(id:string){return this.canCoordinate(id)||!!this.auth.me()?.grants.some(g=>g.labId===id&&g.role==="DOCENTE");}
  canView(r:Reservation){return this.canCoordinate(r.lab_id)||r.requester_id===this.auth.me()?.id;}
  canCancel(r:Reservation){return ["SOLICITADA","APROBADA"].includes(r.status)&&this.canView(r)
    &&new Date(r.starts_at).getTime()>Date.now();}
  selectedLab(){return this.labs().find(l=>l.id===this.labId);}
  localDate(value:string){return new Date(value).toLocaleString("es-PE",{timeZone:"America/Lima",dateStyle:"medium",timeStyle:"short"});}
  toInstant(value:string){return new Date(value+":00-05:00").toISOString();}
  async refresh(page=0){
    this.loading.set(true);this.error.set("");
    try{
      if(!this.labId){this.items.set([]);this.blocks.set([]);this.hours.set([]);this.total.set(0);return;}
      const q=new URLSearchParams({labId:this.labId,page:String(page)});
      const [reservations,blocks,hours]=await Promise.all([
        this.api.request<{items:Reservation[];total:number}>("/calendar/reservations?"+q),
        this.api.request<Block[]>("/calendar/blocks?labId="+this.labId),
        this.api.request<Hour[]>("/calendar/hours?labId="+this.labId),
      ]);
      this.items.set(reservations.items);this.total.set(reservations.total);this.page.set(page);
      this.blocks.set(blocks);this.hours.set(hours);
    }catch(e){this.error.set(errorText(e));}finally{this.loading.set(false);}
  }
  newBooking(){
    this.selected.set(null);this.formError.set("");
    this.form={labId:this.labId,activity:"",startsLocal:"",endsLocal:"",attendees:1,notes:"",direct:false,reason:""};
    this.bookingEditor.set(true);
  }
  async submit(){
    this.busy.set(true);this.formError.set("");
    try{
      const booking={labId:this.form.labId,activity:this.form.activity,startsAt:this.toInstant(this.form.startsLocal),
        endsAt:this.toInstant(this.form.endsLocal),attendees:this.form.attendees,notes:this.form.notes};
      const r=await this.api.request<Reservation>(
        this.form.direct?"/calendar/reservations/direct":"/calendar/reservations","POST",
        this.form.direct?{booking,reason:this.form.reason}:booking);
      this.bookingEditor.set(false);this.notice.set(r.code+(this.form.direct?" · Reserva registrada":" · Solicitud registrada"));
      await this.refresh(0);await this.open(r.id);
    }catch(e){this.formError.set(errorText(e));}finally{this.busy.set(false);}
  }
  async open(id:string){
    this.formError.set("");
    try{const r=await this.api.request<{item:Reservation;events:Event[]}>("/calendar/reservations/"+id);
      this.selected.set(r.item);this.events.set(r.events);this.decision={action:"",reason:""};
    }catch(e){this.error.set(errorText(e));}
  }
  async decide(){const r=this.selected();if(!r)return;
    this.busy.set(true);this.formError.set("");
    try{await this.api.request("/calendar/reservations/"+r.id+"/decision","POST",
      {...this.decision,version:r.version});
      this.notice.set("Reserva actualizada");await this.refresh(this.page());await this.open(r.id);
    }catch(e){this.formError.set(errorText(e));}finally{this.busy.set(false);}
  }
  newBlock(){this.selected.set(null);this.formError.set("");
    this.blockForm={startsLocal:"",endsLocal:"",reason:"",emergency:false};this.blockEditor.set(true);
  }
  async submitBlock(){this.busy.set(true);this.formError.set("");
    try{await this.api.request("/calendar/blocks","POST",{
      labId:this.labId,startsAt:this.toInstant(this.blockForm.startsLocal),endsAt:this.toInstant(this.blockForm.endsLocal),
      reason:this.blockForm.reason,emergency:this.blockForm.emergency,
    });this.blockEditor.set(false);this.notice.set("Bloqueo registrado");await this.refresh();
    }catch(e){this.formError.set(errorText(e));}finally{this.busy.set(false);}
  }
  openBlockCancel(b:Block){this.cancelReason="";this.formError.set("");this.blockCancel.set(b);}
  async cancelBlock(){
    const b=this.blockCancel();if(!b)return;
    this.busy.set(true);this.formError.set("");
    try{await this.api.request("/calendar/blocks/"+b.id+"/cancel","POST",{
      action:"CANCELADA",version:b.version,reason:this.cancelReason});
      this.blockCancel.set(null);this.notice.set("Bloqueo cancelado");await this.refresh();
    }catch(e){this.formError.set(errorText(e));}finally{this.busy.set(false);}
  }
  editHours(){
    const names=["Lunes","Martes","Miércoles","Jueves","Viernes","Sábado","Domingo"];
    this.days.set(names.map((name,i)=>{const h=this.hours().find(x=>x.weekday===i+1);
      return{weekday:i+1,name,enabled:!!h,opens:h?.opens.slice(0,5)||"08:00",closes:h?.closes.slice(0,5)||"20:00"};}));
    this.formError.set("");this.hoursEditor.set(true);
  }
  async saveHours(){this.busy.set(true);this.formError.set("");
    try{await this.api.request("/calendar/hours/"+this.labId,"PUT",
      this.days().filter(d=>d.enabled).map(d=>({weekday:d.weekday,opens:d.opens,closes:d.closes})));
      this.hoursEditor.set(false);this.notice.set("Horario guardado");await this.refresh();
    }catch(e){this.formError.set(errorText(e));}finally{this.busy.set(false);}
  }
}
