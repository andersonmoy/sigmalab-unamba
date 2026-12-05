import { Component, inject, OnInit, signal } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { ApiService, AuthService, Lab, errorText, peruDate } from "./core";
import { MessageComponent, TitleComponent } from "./shared";

interface Failure { code:string; name:string; total:number }
interface Month { month:string; total:number }
interface Report {
  labId:string; from:string; to:string; cutoff:string; zone:string;
  incidentsCreated:number;incidentsAttended:number;incidentsResolved:number;incidentsClosed:number;
  firstAttentionHours:number|null;resolutionHours:number|null;completeFollowupPercent:number|null;
  verifiedOrders:number;verifiedCostPen:number;approvedReservations:number;plannedHours:number;
  topFailures:Failure[];monthlyIncidents:Month[];
}
@Component({selector:"app-reports",standalone:true,imports:[FormsModule,MessageComponent,TitleComponent],templateUrl:"./reports.html"})
export class ReportsComponent implements OnInit {
  api=inject(ApiService);auth=inject(AuthService);
  labs=signal<Lab[]>([]);report=signal<Report|null>(null);loading=signal(false);error=signal("");
  labId="";from="";to="";date=peruDate;
  async ngOnInit(){
    const parts=new Intl.DateTimeFormat("en-CA",{timeZone:"America/Lima",year:"numeric",month:"2-digit",day:"2-digit"}).format(new Date());
    this.to=parts;this.from=parts.slice(0,8)+"01";
    try{this.labs.set(await this.api.request<Lab[]>("/laboratories"));
      this.labId=this.labs().find(l=>l.active)?.id||this.labs()[0]?.id||"";
      if(this.labId)await this.load();
    }catch(e){this.error.set(errorText(e));}
  }
  async load(){this.loading.set(true);this.error.set("");
    try{const query=new URLSearchParams({labId:this.labId,from:this.from,to:this.to});
      this.report.set(await this.api.request<Report>("/reports/summary?"+query));
    }catch(e){this.error.set(errorText(e));this.report.set(null);}finally{this.loading.set(false);}
  }
  csvUrl(){return "/api/v1/reports/equipment.csv?"+new URLSearchParams({labId:this.labId,from:this.from,to:this.to});}
  hours(n:number|null){return n===null?"Sin datos":Number(n).toFixed(2)+" h";}
  percent(n:number|null){return n===null?"Sin datos":Number(n).toFixed(2)+" %";}
  maxMonthly(){return Math.max(1,...(this.report()?.monthlyIncidents.map(x=>Number(x.total))||[]));}
  width(n:number){return Math.max(3,100*Number(n)/this.maxMonthly())+"%";}
}
