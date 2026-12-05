import { Component, inject, OnInit, signal } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { RouterLink } from "@angular/router";
import { ApiService, AuthService, Lab, errorText } from "./core";
import { Equipment } from "./inventory";
import { MessageComponent, ModalComponent, TitleComponent } from "./shared";

interface Plan {
  id: string; lab_id: string; equipment_id: string; assigned_id: string;
  equipment_code: string; equipment_name: string; technician_name: string;
  interval_days: number; next_due: string; checklist: string; active: boolean; version: number;
}
interface Technician { id: string; display_name: string }
interface Page<T> { items: T[]; total: number; page: number }

@Component({ selector: "app-plans", standalone: true,
  imports: [FormsModule, RouterLink, MessageComponent, ModalComponent, TitleComponent],
  templateUrl: "./plans.html" })
export class PlansComponent implements OnInit {
  api=inject(ApiService); auth=inject(AuthService);
  labs=signal<Lab[]>([]); equipment=signal<Equipment[]>([]); technicians=signal<Technician[]>([]);
  items=signal<Plan[]>([]); total=signal(0); page=signal(0);
  loading=signal(true); busy=signal(false); editor=signal(false);
  searching=signal(false); private searchToken=0;
  error=signal(""); formError=signal(""); notice=signal("");
  labId=""; equipmentQuery=""; selected: Plan|null=null;
  form={ equipmentId:"",assignedId:"",intervalDays:30,nextDue:"",checklist:"",active:true,version:0 };
  async ngOnInit(){
    try { this.labs.set(await this.api.request<Lab[]>("/laboratories")); await this.load(); }
    catch(e){this.error.set(errorText(e));this.loading.set(false);}
  }
  canCoordinate(id:string){return this.auth.isAdmin() || !!this.auth.me()?.grants.some(g=>g.labId===id&&g.role==="ENCARGADO");}
  labName(id:string){return this.labs().find(l=>l.id===id)?.name||"Laboratorio";}
  async load(page=0){
    this.loading.set(true);this.error.set("");
    try { const q=new URLSearchParams({page:String(page)});if(this.labId)q.set("labId",this.labId);
      const r=await this.api.request<Page<Plan>>("/preventive-plans?"+q);
      this.items.set(r.items);this.total.set(r.total);this.page.set(page);
    }catch(e){this.error.set(errorText(e));}finally{this.loading.set(false);}
  }
  async searchEquipment(query=this.equipmentQuery){
    const token=++this.searchToken;
    this.form.equipmentId="";this.form.assignedId="";this.technicians.set([]);this.equipment.set([]);
    this.searching.set(true);this.formError.set("");
    try { const r=await this.api.request<Page<Equipment>>("/inventory?q="+encodeURIComponent(query.trim().slice(0,120)));
      if(token!==this.searchToken)return;
      const matches=r.items.filter(e=>e.status!=="BAJA"&&this.canCoordinate(e.labId));
      this.equipment.set(matches);
      if(query.trim()&&!matches.length)this.formError.set("No se encontró un equipo disponible con esa búsqueda.");
    }catch(e){if(token===this.searchToken)this.formError.set(errorText(e));}
    finally{if(token===this.searchToken)this.searching.set(false);}
  }
  queryChanged(){
    ++this.searchToken;this.searching.set(false);
    this.form.equipmentId="";this.form.assignedId="";this.equipment.set([]);this.technicians.set([]);
    this.formError.set("");
  }
  async loadTechnicians(){
    this.form.assignedId="";
    const e=this.equipment().find(e=>e.id===this.form.equipmentId);
    this.technicians.set([]);
    try {if(e){const list=await this.api.request<Technician[]>("/technicians?labId="+e.labId);
      if(this.form.equipmentId===e.id)this.technicians.set(list);}}
    catch(err){if(this.form.equipmentId===e?.id)this.formError.set(errorText(err));}
  }
  async newPlan(){
    this.selected=null;this.formError.set("");this.equipmentQuery="";
    this.form={equipmentId:"",assignedId:"",intervalDays:30,nextDue:"",checklist:"",active:true,version:0};
    await this.searchEquipment();this.technicians.set([]);this.editor.set(true);
  }
  async edit(p:Plan){
    this.selected=p;this.formError.set("");
    this.form={equipmentId:p.equipment_id,assignedId:p.assigned_id,intervalDays:p.interval_days,
      nextDue:p.next_due,checklist:p.checklist,active:p.active,version:p.version};
    this.technicians.set(await this.api.request<Technician[]>("/technicians?labId="+p.lab_id));
    this.editor.set(true);
  }
  async save(){
    if(!this.selected&&!this.equipment().some(e=>e.id===this.form.equipmentId)){
      this.formError.set("Selecciona un equipo de los resultados de la búsqueda.");return;
    }
    this.busy.set(true);this.formError.set("");
    try { await this.api.request("/preventive-plans"+(this.selected?"/"+this.selected.id:""),this.selected?"PUT":"POST",this.form);
      this.editor.set(false);this.notice.set("Plan guardado");await this.load(this.page());
    }catch(e){this.formError.set(errorText(e));}finally{this.busy.set(false);}
  }
  async generate(p:Plan){
    this.busy.set(true);this.error.set("");
    try {await this.api.request("/preventive-plans/"+p.id+"/generate","POST",{});
      this.notice.set("Orden preventiva creada");await this.load(this.page());
    }catch(e){this.error.set(errorText(e));}finally{this.busy.set(false);}
  }
  due(p:Plan){return p.active&&p.next_due<=new Date().toLocaleDateString("en-CA",{timeZone:"America/Lima"});}
}
