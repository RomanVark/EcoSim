"use strict";
const $=id=>document.getElementById(id);
const modelData={
water:{title:"Captación de agua",note:"Volumen potencial mensual; no considera almacenamiento ni demanda efectiva. Uso no potable apropiado.",fields:[["area","Área de techo (m²)",70],["rain","Precipitación mensual (mm)",150],["efficiency","Eficiencia (%)",80,100],["tariff","Tarifa (C$/m³)",10.60]]},
energy:{title:"Ahorro energético",note:"Compara equipos de prestaciones equivalentes y un mes de actividad.",fields:[["devices","Cantidad de equipos",100,null,1],["oldWatts","Potencia actual (W)",60],["newWatts","Potencia propuesta (W)",10],["hours","Horas al día",8,24],["days","Días al mes",20,31,1],["tariff","Tarifa (C$/kWh)",8.3895]]},
recycling:{title:"Reciclaje",note:"La recuperación debe ajustarse a materiales realmente reciclables.",fields:[["people","Personas",500,null,1],["kgPerPerson","kg diarios por persona",1],["days","Días al mes",20,31,1],["recovery","Recuperación (%)",40,100]]},
compost:{title:"Compostaje",note:"Producción potencial después de completar el proceso.",fields:[["dailyKg","Residuos diarios (kg)",25],["days","Días al mes",20,31,1],["yield","Rendimiento (%)",35,100]]},
forest:{title:"Reforestación",note:"Modelo hipotético de captura constante; no certifica créditos de carbono.",fields:[["trees","Árboles plantados",100,null,1],["survival","Supervivencia (%)",85,100],["kgPerTreeYear","Captura supuesta (kg CO₂/árbol/año)",15],["years","Años",5,100,1]]},
carbon:{title:"Transporte individual",note:"Emisiones directas estimadas; factor editable, distancia sustituida por caminata o bicicleta.",fields:[["dailyKm","Distancia diaria (km)",20],["days","Días al mes",20,31,1],["factor","Factor directo (kg CO₂/km)",0.19975],["reduction","Distancia sustituida (%)",40,100]]},
business:{title:"Huella empresarial",note:"Inventario parcial: combustible propio (alcance 1) y electricidad comprada (alcance 2). No incluye alcance 3 ni otras fuentes.",fields:[["kwh","Electricidad mensual (kWh)",1000],["fuelLiters","Gasolina mensual (L)",150],["electricFactor","Factor eléctrico (kg CO₂e/kWh)",0.295],["fuelFactor","Factor gasolina (kg CO₂/L)",2.35],["electricReduction","Reducción eléctrica (%)",30,100],["fuelReduction","Reducción combustible (%)",33.33333333333333,100]]},
plan:{title:"Plan ambiental anual",note:"Ahorro combinado de energía, agua y gasolina, con meses de aprovechamiento independientes. Costos variables lineales y mantenimiento mensual; no es una factura ni una medición.",fields:[["savedKwh","kWh evitados por mes activo",50],["electricMonths","Meses con ahorro eléctrico",12,12,1],["savedWaterM3","m³ evitados por mes activo",3],["waterMonths","Meses con ahorro de agua",6,12,1],["savedFuelLiters","Litros evitados por mes activo",13.6],["fuelMonths","Meses con ahorro de combustible",12,12,1],["electricTariff","Tarifa eléctrica (C$/kWh)",8.3895],["waterTariff","Tarifa de agua (C$/m³)",10.6],["fuelPrice","Gasolina (C$/L)",47.82],["electricFactor","Factor eléctrico (kg CO₂e/kWh)",.295],["fuelFactor","Gasolina (kg CO₂/L)",2.35],["investment","Inversión inicial (C$)",4000],["maintenance","Mantenimiento mensual (C$)",50]]},
investment:{title:"Evaluación económica",note:"Retorno simple; sin inflación, financiación ni variación de tarifas. Sin ahorro positivo no hay recuperación.",fields:[["investment","Inversión inicial (C$)",15000],["monthlySaving","Ahorro bruto mensual (C$)",1800],["maintenance","Mantenimiento mensual (C$)",200]]}};
const labels={annualSavedKwh:"Electricidad evitada (kWh/año)",annualSavedWaterM3:"Agua sustituida (m³/año)",annualSavedFuelLiters:"Gasolina evitada (L/año)",annualElectricCo2e:"Emisiones eléctricas evitadas (kg CO₂e/año, aprox.)",annualFuelCo2:"CO₂ directo evitado (kg/año)",grossActiveMonth:"Ahorro bruto si todas las medidas están activas (C$/mes)",grossAnnual:"Ahorro bruto anual (C$)",liters:"Agua captada (L/mes)",cubicMeters:"Agua captada (m³/mes)",potentialSaving:"Ahorro potencial (C$/mes)",currentKwh:"Consumo actual (kWh/mes)",proposedKwh:"Consumo propuesto (kWh/mes)",savedKwh:"Ahorro energético (kWh/mes)",saving:"Ahorro (C$/mes)",totalKg:"Residuos generados (kg/mes)",recoveredKg:"Residuos recuperados (kg/mes)",remainingKg:"Residuos restantes (kg/mes)",organicKg:"Orgánicos aprovechados (kg/mes)",compostKg:"Compost potencial (kg)",expectedTrees:"Supervivientes esperados",hypotheticalCo2Kg:"Captura hipotética (kg CO₂)",currentCo2e:"Emisiones actuales (kg CO₂e/mes)",proposedCo2e:"Emisiones propuestas (kg CO₂e/mes)",avoidedCo2e:"Emisiones evitadas (kg CO₂e/mes)",scope1Kg:"Alcance 1 parcial (kg CO₂e/mes)",scope2Kg:"Alcance 2 parcial (kg CO₂e/mes)",annualAvoidedCo2e:"Emisiones evitadas (kg CO₂e/año)",netMonthly:"Ahorro neto (C$/mes)",netAnnual:"Ahorro neto (C$/año)",firstYearBalance:"Balance primer año (C$)",paybackMonths:"Recuperación (meses)"};
let model="water",last=null,baseline=null,csrf=null;
let references=new Map(), revision=0;
const fmt=v=>Number(v).toLocaleString("es-NI",{maximumFractionDigits:3});
function el(tag,text,cls){const e=document.createElement(tag);if(text!==undefined)e.textContent=text;if(cls)e.className=cls;return e}
function status(s){$("status").textContent=s}
function clearResult(){revision++;last=null;$("results").textContent="Introduce los datos y calcula.";["save","export","baseline"].forEach(id=>$(id).disabled=true);$("comparison").replaceChildren()}
function selectModel(key){model=key;baseline=null;clearResult();$("model-title").textContent=modelData[key].title;$("model-note").textContent=modelData[key].note;$("fields").replaceChildren();for(const [id,label,value,max,step] of modelData[key].fields){const l=el("label",label),i=el("input");i.name=id;i.type="number";i.min="0";i.max=String(max??1e9);i.step=String(step??"any");i.required=true;i.value=defaultValue(key,id,value);l.append(i);$("fields").append(l)}for(const b of $("models").children)b.setAttribute("aria-pressed",String(b.dataset.model===key))}
for(const [key,m] of Object.entries(modelData)){const b=el("button",m.title);b.type="button";b.dataset.model=key;b.addEventListener("click",()=>selectModel(key));$("models").append(b)}
async function api(path,options={}){const r=await fetch(path,{...options,headers:{"Content-Type":"application/json",...(options.headers||{})},cache:"no-store"});if(r.status===401)throw new Error("Inicia sesión para continuar.");if(r.status===403)throw new Error("No tienes permiso para esta operación o la sesión expiró.");if(r.status===409)throw new Error("El usuario no está disponible o el registro ya existe.");if(!r.ok){let msg="Error HTTP "+r.status;try{msg=(await r.json()).error||msg}catch{}throw new Error(msg)}return r.json()}
function renderResult(result){$("results").replaceChildren();for(const [k,v] of Object.entries(result.outputs)){const c=el("div",undefined,"metric");c.append(el("span",labels[k]||k),el("strong",fmt(v)));$("results").append(c)}if(["investment","plan"].includes(result.model)&&!("paybackMonths" in result.outputs))$("results").append(el("p","No existe recuperación con el ahorro neto actual."));compare()}
function compare(){const target=$("comparison");target.replaceChildren();if(!baseline||!last||baseline.model!==last.model||baseline.profile!==last.profile)return;target.append(el("h4","Comparación con escenario base"));const table=el("table"),head=el("tr");for(const name of ["Indicador","Base","Nuevo","Variación"])head.append(el("th",name));const thead=el("thead");thead.append(head);table.append(thead);const tb=el("tbody");for(const [k,v] of Object.entries(last.outputs)){if(!(k in baseline.outputs))continue;const old=baseline.outputs[k],row=el("tr");for(const t of [labels[k]||k,fmt(old),fmt(v),fmt(v-old)])row.append(el("td",t));tb.append(row)}table.append(tb);target.append(table)}
$("form").addEventListener("input",clearResult);$("profile").addEventListener("change",()=>{baseline=null;selectModel(model)});
$("form").addEventListener("submit",async e=>{e.preventDefault();clearResult();const payload={model,profile:$("profile").value,inputs:Object.fromEntries([...new FormData(e.target)].map(([k,v])=>[k,Number(v)]))};const requestRevision=revision;try{const result=await api("/api/calculate",{method:"POST",body:JSON.stringify(payload)});if(revision!==requestRevision||model!==payload.model||$("profile").value!==payload.profile)return;last=result;renderResult(last);["save","export","baseline"].forEach(id=>$(id).disabled=false);status("Cálculo completado.")}catch(err){status(err.message)}});
$("baseline").onclick=()=>{baseline=structuredClone(last);compare();status("Escenario base fijado. Cambia los datos y calcula de nuevo.")};
$("export").onclick=()=>{const csv=["indicador,valor",...Object.entries(last.outputs).map(([k,v])=>k+","+v)].join("\n");const u=URL.createObjectURL(new Blob([csv],{type:"text/csv;charset=utf-8"}));const a=el("a");a.href=u;a.download="ecosim-"+last.model+".csv";a.click();URL.revokeObjectURL(u)};
async function token(){csrf=await api("/api/csrf");return csrf}
$("save").onclick=async()=>{try{const label=$("label").value.trim();if(!label)throw new Error("Escribe un nombre para guardar.");const r=last;if(!r)throw new Error("Calcula primero.");const organizationId=activeOrg()?.id??null;const t=await token();await api("/api/history",{method:"POST",headers:{[t.headerName]:t.token},body:JSON.stringify({label,organizationId,simulation:{model:r.model,profile:r.profile,inputs:r.inputs}})});status("Escenario guardado.");await loadHistory()}catch(err){status(err.message)}};
async function loadHistory(){try{const scope=activeOrg()?.id??null;const rows=await api("/api/history"+(scope?"?organizationId="+scope:""));if(scope!==(activeOrg()?.id??null))return;const h=$("history");h.replaceChildren();for(const r of rows){const d=el("div",undefined,"history-entry");d.append(el("strong",r.label),el("p",modelData[r.model]?.title+" · "+r.profile+" · "+new Date(r.createdAt).toLocaleString()),el("p",Object.entries(r.outputs).map(([k,v])=>(labels[k]||k)+": "+fmt(v)).join(" | ")));h.append(d)}if(!rows.length)h.textContent="No hay escenarios guardados en este espacio."}catch(err){status(err.message)}}
$("load").onclick=loadHistory;
$("logout").onclick=async()=>{try{const t=await token();await fetch("/logout",{method:"POST",headers:{[t.headerName]:t.token}});location.assign("/")}catch(err){status(err.message)}};
function defaultValue(key,id,value){
 const profile=$("profile").value;
 const code=(key==="water"&&id==="tariff"||key==="plan"&&id==="waterTariff")?(profile==="INDIVIDUAL"?"water_home":"water_company"):
 (key==="energy"&&id==="tariff"||key==="plan"&&id==="electricTariff")?({INDIVIDUAL:"electric_home",INSTITUTION:"electric_institution",COMPANY:"electric_company"}[profile]):
 key==="recycling"&&id==="kgPerPerson"?(profile==="INSTITUTION"?"campus_waste":profile==="INDIVIDUAL"?"urban_waste":null):
 (key==="business"||key==="plan")&&id==="electricFactor"?"grid_factor":(key==="business"||key==="plan")&&id==="fuelFactor"?"gasoline_factor":key==="plan"&&id==="fuelPrice"?"gasoline_price":null;
 if(key==="carbon"&&id==="factor")return .085*(references.get("gasoline_factor")?.value??2.35);
 const fallback={water_home:10.60,water_company:26,electric_home:8.3895,electric_institution:6.5386,electric_company:8.7228,campus_waste:.07,urban_waste:1,grid_factor:.295,gasoline_factor:2.35,gasoline_price:47.82};
 return references.get(code)?.value??fallback[code]??value;
}
async function loadReferences(){
 try{const data=await api("/api/references");references=new Map(data.map(r=>[r.code,r]));const list=$("reference-list");list.replaceChildren();
 for(const r of data){const d=el("div",undefined,"history-entry");d.append(el("strong",r.label+": "+fmt(r.value)+" "+r.unit),el("p",r.source+" · "+r.period+" · v"+r.version),el("p",r.limitation));list.append(d)}
 if(revision===1)selectModel(model);
 }catch(err){$("reference-list").textContent="No se pudo cargar el catálogo; los valores iniciales son referencias fechadas del informe."}
}
let organizations=[];
function activeOrg(){return organizations.find(o=>String(o.id)===$("workspace-select").value)}
function applyWorkspace(){
 const o=activeOrg();$("profile").disabled=!!o;
 if(o)$("profile").value=o.profile;
 $("workspace-info").textContent=o?"Espacio compartido: "+o.name+" ("+o.role+"). Los miembros pueden consultar las simulaciones guardadas aquí.":"Espacio personal: solo tu cuenta puede consultar los registros.";
 $("members-details").hidden=o?.role!=="OWNER";
 $("history").replaceChildren();selectModel(model);
}
async function postPrivate(path,body){const t=await token();return api(path,{method:"POST",headers:{[t.headerName]:t.token},body:JSON.stringify(body)})}
async function refreshOrganizations(selectId){
 organizations=await api("/api/organizations");
 const select=$("workspace-select");const prior=selectId??select.value;
 select.replaceChildren(new Option("Historial personal",""));
 for(const o of organizations)select.append(new Option(o.name+" ("+o.role+")",String(o.id)));
 select.value=organizations.some(o=>String(o.id)===String(prior))?String(prior):"";
 applyWorkspace();
}
async function loadAccount(){
 try{const account=await api("/api/me");$("account-name").textContent=account.username;
 $("login-link").hidden=true;$("register-link").hidden=true;$("logout").hidden=false;$("guest-account").hidden=true;$("member-account").hidden=false;
 await refreshOrganizations();
 }catch(err){$("member-account").hidden=true}
}
$("register-form").addEventListener("submit",async e=>{e.preventDefault();try{const body=Object.fromEntries(new FormData(e.target));await postPrivate("/api/register",body);e.target.reset();location.assign("/login")}catch(err){status(err.message)}});
$("organization-form").addEventListener("submit",async e=>{e.preventDefault();try{const o=await postPrivate("/api/organizations",Object.fromEntries(new FormData(e.target)));e.target.reset();await refreshOrganizations(o.id);status("Organización creada.")}catch(err){status(err.message)}});
$("member-form").addEventListener("submit",async e=>{e.preventDefault();try{const o=activeOrg();if(!o)throw new Error("Selecciona una organización.");await postPrivate("/api/organizations/"+o.id+"/members",Object.fromEntries(new FormData(e.target)));e.target.reset();status("Miembro agregado.")}catch(err){status(err.message)}});
$("workspace-select").addEventListener("change",applyWorkspace);
const examples={
 homeModerate:["INDIVIDUAL",30,2,6,6.8,1600,30],
 homeIntensive:["INDIVIDUAL",50,3,6,13.6,4000,50],
 campusModerate:["INSTITUTION",800,20,12,0,90000,1000],
 campusIntensive:["INSTITUTION",1600,40,12,0,180000,2000],
 companyModerate:["COMPANY",150,0,0,30,8000,250],
 companyIntensive:["COMPANY",300,0,0,50,20000,450]
};
$("case-load").onclick=()=>{
 const [profile,e,w,wm,f,investment,maintenance]=examples[$("case-select").value];
 if(activeOrg()&&activeOrg().profile!==profile){status("El caso no coincide con el perfil de tu espacio. Selecciona el espacio personal.");return}
 $("profile").value=profile;selectModel("plan");
 const values={savedKwh:e,savedWaterM3:w,waterMonths:wm,savedFuelLiters:f,electricMonths:12,fuelMonths:12,investment,maintenance};
 for(const [key,value] of Object.entries(values))$("form").elements.namedItem(key).value=value;
 $("simular").scrollIntoView();status("Caso académico cargado. Pulsa Calcular impacto. Las inversiones y consumos son hipotéticos.");
};
selectModel("water");loadReferences();loadAccount();if("serviceWorker" in navigator)navigator.serviceWorker.register("/sw.js").catch(()=>{});
