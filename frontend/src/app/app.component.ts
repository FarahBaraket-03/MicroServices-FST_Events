import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ApiService } from './api.service';
import { Logistics, Participant, Tache, EventInput, EventStats, GlobalStats, CircuitBreakers } from './models';
import { Observable, Subscription, catchError, concatMap, forkJoin, of, range, switchMap, timer } from 'rxjs';
type Page='events'|'participants'|'logistics'|'supervision';
@Component({selector:'app-root',standalone:true,imports:[CommonModule,FormsModule],templateUrl:'./app.component.html'})
export class AppComponent implements OnInit, OnDestroy {
  private api=inject(ApiService);
  page:Page='events'; busy=false; error=''; success=''; query='';
  events:EventStats[]=[]; participants:Participant[]=[]; logistics:Logistics[]=[];
  editingEvent=false; event:EventInput=this.emptyEvent();
  editingParticipant=false; editingLogistics=false;
  participant:Participant=this.emptyParticipant(); logistic:Logistics=this.emptyLogistic();
  readonly taches:Tache[]=['INVITE','ORGANISATEUR','SERVEUR','ANIMATEUR'];
  // Supervision: refreshed every 5 s while the tab is open; each source fails independently.
  summary:GlobalStats|null=null; breakers:CircuitBreakers['circuitBreakers']|null=null; monitored=false;
  instances:Record<string,number>={}; balancing=false; private poll?:Subscription;
  readonly tools=[{label:'Grafana',url:'http://localhost:3000'},{label:'Zipkin',url:'http://localhost:9411'},{label:'Eureka',url:'http://localhost:8761'},{label:'Prometheus',url:'http://localhost:9090/targets'},{label:'Axon Server',url:'http://localhost:8024'}];
  ngOnInit(){this.reload();}
  ngOnDestroy(){this.poll?.unsubscribe();}
  emptyEvent():EventInput{const today=new Date().toISOString().slice(0,10);return {description:'',dateDebut:today,dateFin:today,participantIds:[],logisticsIds:[]};}
  loadEventChoices(){forkJoin({participants:this.api.participants(),logistics:this.api.logistics()}).subscribe({next:r=>{this.participants=r.participants;this.logistics=r.logistics;this.editingEvent=true;this.busy=false},error:e=>this.fail(e)});}
  newEvent(){this.event=this.emptyEvent();this.busy=true;this.loadEventChoices();}
  editEvent(id:number){this.busy=true;this.api.getEvent(id).subscribe({next:e=>{this.event=e;this.loadEventChoices()},error:e=>this.fail(e)});}
  saveEvent(){if(!this.event.description.trim())return;this.busy=true;const op=this.event.idEvent?this.api.updateEvent(this.event):this.api.createEvent(this.event);op.subscribe({next:()=>{this.editingEvent=false;this.success='Événement enregistré.';this.reload()},error:e=>this.fail(e)});}
  removeEvent(id:number){if(!confirm('Supprimer cet événement ?'))return;this.api.deleteEvent(id).subscribe({next:()=>this.reload(),error:e=>this.fail(e)});}
  emptyParticipant():Participant{return {nom:'',prenom:'',tache:'INVITE'};}
  emptyLogistic():Logistics{return {description:'',reserve:false,prixUnit:0,quantite:1};}
  switchPage(p:Page){this.page=p;this.query='';this.error='';this.success='';this.poll?.unsubscribe();this.reload();}
  reload(){this.busy=true;this.error='';
    if(this.page==='events')this.api.events().subscribe({next:r=>{this.events=r;this.busy=false},error:e=>this.fail(e)});
    if(this.page==='participants')this.api.participants().subscribe({next:r=>{this.participants=r;this.busy=false},error:e=>this.fail(e)});
    if(this.page==='logistics')this.api.logistics().subscribe({next:r=>{this.logistics=r;this.busy=false},error:e=>this.fail(e)});
    if(this.page==='supervision'){this.poll?.unsubscribe();this.poll=timer(0,5000).pipe(switchMap(()=>this.monitor())).subscribe(r=>{
      this.summary=r.summary;this.events=r.events??[];this.breakers=r.breakers?.circuitBreakers??null;this.monitored=true;this.busy=false;});}
  }
  private monitor(){const soft=<T>(o:Observable<T>)=>o.pipe(catchError(()=>of(null)));
    return forkJoin({summary:soft(this.api.summary()),events:soft(this.api.events()),breakers:soft(this.api.breakers())});}
  /** Six sequential calls through the Gateway; more than one instance id proves load balancing. */
  testBalancing(){this.balancing=true;this.instances={};
    range(0,6).pipe(concatMap(()=>this.api.instance())).subscribe({
      next:r=>this.instances[r.instance]=(this.instances[r.instance]??0)+1,
      error:e=>{this.balancing=false;this.fail(e)},complete:()=>this.balancing=false});}
  breakerClass(state:string){return state==='CLOSED'?'reserved':state==='OPEN'||state==='FORCED_OPEN'?'open':'half';}
  tasks(e:EventStats){return e.participantsParTache?this.taches.filter(t=>e.participantsParTache![t]).map(t=>`${t} ${e.participantsParTache![t]}`).join(' · ')||'—':'Indisponible';}
  fail(e:unknown){this.busy=false;this.error=e instanceof HttpErrorResponse?`Erreur HTTP ${e.status||'réseau'} : ${e.error?.detail || e.error?.message || e.message}`:'Une erreur est survenue.';}
  get filteredParticipants(){const q=this.query.toLocaleLowerCase();return this.participants.filter(p=>`${p.nom} ${p.prenom} ${p.tache}`.toLocaleLowerCase().includes(q));}
  get filteredLogistics(){const q=this.query.toLocaleLowerCase();return this.logistics.filter(l=>l.description.toLocaleLowerCase().includes(q));}
  get filteredEvents(){const q=this.query.toLocaleLowerCase();return this.events.filter(e=>JSON.stringify(e).toLocaleLowerCase().includes(q));}
  get reservedCount(){return this.logistics.filter(l=>l.reserve).length;}
  get logisticsTotal(){return this.logistics.reduce((s,l)=>s+l.prixUnit*l.quantite,0);}
  newParticipant(){this.participant=this.emptyParticipant();this.editingParticipant=true;this.error='';}
  editParticipant(p:Participant){this.participant={idPart:p.idPart,nom:p.nom,prenom:p.prenom,tache:p.tache};this.editingParticipant=true;this.error='';}
  saveParticipant(){if(!this.participant.nom.trim()||!this.participant.prenom.trim())return;
    this.busy=true;const op=this.participant.idPart?this.api.updateParticipant(this.participant):this.api.addParticipant(this.participant);
    op.subscribe({next:()=>{this.editingParticipant=false;this.success='Participant enregistré.';this.reload()},error:e=>this.fail(e)});
  }
  removeParticipant(p:Participant){if(p.idPart==null||!confirm(`Supprimer ${p.prenom} ${p.nom} ?`))return;
    this.api.deleteParticipant(p.idPart).subscribe({next:()=>{this.success='Participant supprimé.';this.reload()},error:e=>this.fail(e)});
  }
  newLogistic(){this.logistic=this.emptyLogistic();this.editingLogistics=true;this.error='';}
  editLogistic(l:Logistics){this.logistic={...l};this.editingLogistics=true;this.error='';}
  saveLogistic(){if(!this.logistic.description.trim()||this.logistic.prixUnit<0||this.logistic.quantite<1)return;
    this.busy=true;
    const l=this.logistic;
    const original=this.logistics.find(item=>item.idLog===l.idLog);
    const onlyReservation=original && original.reserve!==l.reserve &&
      original.description===l.description && original.prixUnit===l.prixUnit && original.quantite===l.quantite;
    const op=!l.idLog ? this.api.addLogistics(l) : onlyReservation
      ? this.api.reserveLogistics(l.idLog,l.reserve) : this.api.updateLogistics(l);
    op.subscribe({next:()=>{this.editingLogistics=false;this.success='Commande acceptée. Actualisez si la projection est encore en cours.';this.api.waitForProjection().subscribe(()=>this.reload())},error:e=>this.fail(e)});
  }
  removeLogistic(l:Logistics){if(l.idLog==null||!confirm(`Supprimer « ${l.description} » ?`))return;
    this.api.deleteLogistics(l.idLog).subscribe({next:()=>{this.success='Suppression acceptée. Actualisez si nécessaire.';this.api.waitForProjection().subscribe(()=>this.reload())},error:e=>this.fail(e)});
  }
  money(n:number|null):string{return new Intl.NumberFormat('fr-FR',{style:'currency',currency:'TND'}).format(n||0);}
}
