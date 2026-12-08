import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environments/environment';
@Component({selector:'app-rangos',standalone:true,imports:[CommonModule,FormsModule],templateUrl:'./rangos.component.html',styleUrls:['./administracion.component.css','./rangos.component.css']})
export class RangosComponent implements OnInit {
 base=environment.backendUrl+'/api/admin'; filas:any[]=[]; economia:any={tarifas:[],globales:[]}; reglas:any[]=[]; error=''; mensaje=''; ocupado=false; edit:any=null; tarifa:number|null=null; horas=7; extra=1000; regla:any=null; tab='rangos';
 claves=[{k:'EMPLEADOS',n:'Gestionar empleados'},{k:'PRIMAS_ADMIN',n:'Gestionar primas'},{k:'VEHICULOS_ADMIN',n:'Gestionar vehículos'},{k:'ELIMINAR_FACTURAS',n:'Eliminar facturas'},{k:'CONVENIOS_ADMIN',n:'Gestionar convenios'}];
 constructor(private http:HttpClient,private cd:ChangeDetectorRef){} ngOnInit(){this.cargar();}
 fallo(e:any){this.error=e.error?.message||e.message||'Error de operación';this.ocupado=false;this.cd.detectChanges();}
 cargar(){this.http.get<any[]>(this.base+'/gestion-rangos').subscribe({next:x=>{this.filas=x.reverse();this.cd.detectChanges();},error:e=>this.fallo(e)});this.http.get<any>(this.base+'/economia').subscribe({next:x=>{this.economia=x;let g=this.ultima(x.globales);if(g){this.horas=g.minutosBase/60;this.extra=g.importeHoraExtra;}this.cd.detectChanges();},error:e=>this.fallo(e)});this.http.get<any[]>(this.base+'/ascensos').subscribe({next:x=>{this.reglas=x;this.cd.detectChanges();},error:e=>this.fallo(e)});}
 ultima(a:any[]){return [...a].sort((x,y)=>y.vigenteDesde.localeCompare(x.vigenteDesde))[0];}
 abrir(r?:any){this.edit=r?JSON.parse(JSON.stringify(r)):{id:null,protegido:false,datos:{nombre:'',nivel:1,departamento:'MECANICA',discordRoleId:'',activo:false,accesoAdministracion:false,permisos:Object.fromEntries(this.claves.map(c=>[c.k,false]))}};let t=this.ultima(this.economia.tarifas.filter((x:any)=>x.rangoId===this.edit.id));this.tarifa=t?(t.porcentajePrima??t.importeHora):null;}
 toggleRango(r:any){if(this.edit?.id===r.id){this.cerrar();}else{this.abrir(r);}}
 cerrar(){this.edit=null;this.tarifa=null;}
 guardar(){let e=this.edit;this.enviar(e.id?this.http.put(this.base+'/gestion-rangos/'+e.id,e.datos):this.http.post(this.base+'/gestion-rangos',e.datos),(x:any)=>{if(this.edit===e){this.edit=x;}});}
 guardarTarifa(){let d=this.edit.datos;this.enviar(this.http.put(this.base+'/economia/rangos/'+this.edit.id,{porcentajePrima:d.departamento==='MECANICA'?this.tarifa:null,importeHora:d.departamento==='SEGURIDAD'?this.tarifa:null}));}
 global(){this.enviar(this.http.put(this.base+'/economia/global',{minutosBase:Math.round(this.horas*60),importeHoraExtra:this.extra}));}
 abrirRegla(r?:any){this.regla=r?{...r,horas:r.minutosMinimos/60}:{origenId:null,destinoId:null,automatico:true,modoHoras:'ACUMULADAS',diasMinimos:7,semanasConsecutivas:2,horas:7};}
 guardarRegla(){let r=this.regla;this.enviar(this.http.put(this.base+'/ascensos/'+r.origenId,{...r,minutosMinimos:Math.round(r.horas*60)}),()=>this.regla=null);}
 borrarRegla(r:any){if(confirm('¿Eliminar regla de ascenso?'))this.enviar(this.http.delete(this.base+'/ascensos/'+r.origenId));}
 nombre(id:number){return this.filas.find(x=>x.id===id)?.datos.nombre||id;}
 enviar(obs:any,cb?:(x:any)=>void){this.ocupado=true;this.error='';this.mensaje='';obs.subscribe({next:(x:any)=>{this.ocupado=false;this.mensaje='Cambios guardados';cb?.(x);this.cargar();this.cd.detectChanges();},error:(e:any)=>this.fallo(e)});}
}
