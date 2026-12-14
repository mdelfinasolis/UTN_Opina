// Prueba de la etapa 8: repite contra la API los pedidos que arman las pantallas del administrador
// de CU30 a CU36 (mismos cuerpos JSON, multipart y encabezados), incluida la verificación previa de CORS
// que hace el navegador desde el origen del frontend.
//
// Uso: API=http://localhost:8080/api ORIGEN=http://localhost:3000 node pruebas/etapa8_frontend.mjs
// La API tiene que admitir ese origen (CORS_ORIGENES). Deja una carrera importada y una asociación nueva;
// lo demás (materia en curso, asignación, año del plan) vuelve a su estado al terminar.
const API = process.env.API ?? "http://localhost:8080/api";
const ORIGEN = process.env.ORIGEN ?? "http://localhost:3000";
let token = null, ok = 0, mal = 0;
async function pedir(metodo, ruta, { cuerpo, formulario } = {}) {
  const h = { Origin: ORIGEN };
  if (token) h.Authorization = `Bearer ${token}`;
  let body;
  if (formulario) body = formulario; else if (cuerpo !== undefined) { h["Content-Type"] = "application/json"; body = JSON.stringify(cuerpo); }
  const r = await fetch(API + ruta, { method: metodo, headers: h, body });
  const t = await r.text();
  return { estado: r.status, cors: r.headers.get("access-control-allow-origin"), json: t ? JSON.parse(t) : null };
}
function verificar(desc, cond, extra = "") { cond ? ok++ : mal++; console.log(`${cond ? "OK " : "MAL"} ${desc} ${cond ? "" : extra}`); }

// Preflight de CORS como lo hace el navegador
const pre = await fetch(API + "/admin/plan-estudio", { method: "OPTIONS", headers: { Origin: ORIGEN, "Access-Control-Request-Method": "PUT", "Access-Control-Request-Headers": "authorization,content-type" } });
verificar("preflight CORS desde 3001", pre.headers.get("access-control-allow-origin") === ORIGEN, pre.status);

let r = await pedir("POST", "/admin/acceso/ingreso", { cuerpo: { usuario: "admin.opina", contrasena: "Admin2026" } });
if (r.estado !== 200) {
  r = await pedir("POST", "/admin/acceso/ingreso", { cuerpo: { usuario: "admin.opina", contrasena: "Inicial2026" } });
  token = r.json.token;
  await pedir("PUT", "/admin/acceso/contrasena-inicial", { cuerpo: { nuevaContrasena: "Admin2026", confirmacion: "Admin2026" } });
} else token = r.json.token;
verificar("ingreso admin", !!token && r.cors === ORIGEN);

// ---- CU30 / CU31
const carreras = (await pedir("GET", "/admin/carreras/activas")).json;
const materias = (await pedir("GET", "/admin/materias/activas")).json;
verificar("selects de asociaciones", carreras.length > 0 && materias.length > 0);
const c = carreras[0];
let plan = (await pedir("GET", `/admin/plan-estudio/carreras/${c.id}`)).json;
const asociadas = new Set(plan.map((a) => a.idMateria));
const libre = materias.find((m) => !asociadas.has(m.id));
if (libre) {
  r = await pedir("POST", "/admin/plan-estudio", { cuerpo: { idCarrera: c.id, idMateria: libre.id, anioPlan: 2, materia: null, materiaActiva: true } });
  verificar("CU30 asociar (cuerpo del formulario)", r.estado === 201, JSON.stringify(r));
}
const una = plan[0];
r = await pedir("POST", "/admin/plan-estudio", { cuerpo: { idCarrera: c.id, idMateria: una.idMateria, anioPlan: 1, materia: null, materiaActiva: true } });
verificar("CU30 asociación existente → 409 con mensaje", r.estado === 409 && /ya/.test(r.json.mensaje), JSON.stringify(r.json));
r = await pedir("POST", "/admin/plan-estudio", { cuerpo: { idCarrera: c.id, idMateria: null, anioPlan: 1, materia: null, materiaActiva: true } });
verificar("CU30 campo vacío → 400 con errores por campo", r.estado === 400 && r.json.errores && Object.keys(r.json.errores).length > 0, JSON.stringify(r.json));
const otroAnio = una.anioPlan === 5 ? 4 : una.anioPlan + 1;
r = await pedir("PUT", "/admin/plan-estudio", { cuerpo: { idCarrera: c.id, idMateria: una.idMateria, anioPlan: otroAnio, materia: null, materiaActiva: true } });
verificar("CU31 modificar año", r.estado === 204, JSON.stringify(r));
plan = (await pedir("GET", `/admin/plan-estudio/carreras/${c.id}`)).json;
verificar("CU31 la tabla muestra el año nuevo", plan.find((a) => a.idMateria === una.idMateria).anioPlan === otroAnio);
await pedir("PUT", "/admin/plan-estudio", { cuerpo: { idCarrera: c.id, idMateria: una.idMateria, anioPlan: una.anioPlan, materia: null, materiaActiva: true } });

// ---- CU32 / CU33
r = await pedir("GET", "/admin/materias-en-curso/alumnos/99998");
verificar("CU32 legajo inexistente → mensaje de la ficha", r.estado === 404 && r.json.mensaje === "No se encontró un alumno activo con el legajo ingresado", JSON.stringify(r.json));
const alumnos = (await pedir("GET", "/admin/alumnos?estado=ACTIVO")).json.elementos;
const al = alumnos.find((a) => a.idsCarreras?.length) ?? alumnos[0];
r = await pedir("GET", `/admin/materias-en-curso/alumnos/${al.legajo}`);
verificar("CU32 buscar alumno: ids y nombres de carreras alineados", r.estado === 200 && r.json.idsCarreras.length === r.json.carreras.length, JSON.stringify(r.json));
const idC = r.json.idsCarreras[0];
const activasC = (await pedir("GET", `/admin/plan-estudio/carreras/${idC}/materias-activas`)).json;
const enCursoAntes = await pedir("GET", `/admin/materias-en-curso/alumnos/${al.legajo}/materias`);
const ya = new Set((enCursoAntes.estado === 200 ? enCursoAntes.json : []).filter((m) => m.idCarrera === idC).map((m) => m.idMateria));
const nueva = activasC.find((m) => !ya.has(m.idMateria));
r = await pedir("POST", "/admin/materias-en-curso", { cuerpo: { id: null, legajo: al.legajo, idCarrera: idC, carrera: null, idMateria: nueva.idMateria, materia: null } });
verificar("CU32 registrar", r.estado === 201, JSON.stringify(r));
r = await pedir("POST", "/admin/materias-en-curso", { cuerpo: { id: null, legajo: al.legajo, idCarrera: idC, carrera: null, idMateria: nueva.idMateria, materia: null } });
verificar("CU32 repetida → 409", r.estado === 409, JSON.stringify(r.json));
const lista = (await pedir("GET", `/admin/materias-en-curso/alumnos/${al.legajo}/materias`)).json;
const reg = lista.find((m) => m.idCarrera === idC && m.idMateria === nueva.idMateria);
verificar("CU33 lista con id, materia y carrera", reg && reg.id && reg.materia && reg.carrera);
r = await pedir("DELETE", `/admin/materias-en-curso/${reg.id}`);
verificar("CU33 quitar", r.estado === 204, JSON.stringify(r));

// ---- CU34 / CU35
const docentes = (await pedir("GET", "/admin/docentes/activos")).json;
verificar("CU34 docentes activos con apellido", docentes.length > 0 && docentes[0].apellido);
const idM = activasC[0].idMateria;
const antes = await pedir("GET", `/admin/asignaciones?idCarrera=${idC}&idMateria=${idM}`);
const asignados = new Set((antes.estado === 200 ? antes.json : []).map((a) => a.dniDocente));
const doc = docentes.find((d) => !asignados.has(d.dni));
r = await pedir("POST", "/admin/asignaciones", { cuerpo: { id: null, dniDocente: doc.dni, docente: null, idCarrera: idC, idMateria: idM } });
verificar("CU34 asignar", r.estado === 201, JSON.stringify(r));
r = await pedir("POST", "/admin/asignaciones", { cuerpo: { id: null, dniDocente: doc.dni, docente: null, idCarrera: idC, idMateria: idM } });
verificar("CU34 repetida → 409", r.estado === 409, JSON.stringify(r.json));
r = await pedir("POST", "/admin/asignaciones", { cuerpo: { id: null, dniDocente: "", docente: null, idCarrera: idC, idMateria: idM } });
verificar("CU34 sin docente → 400 con errores.dniDocente", r.estado === 400 && r.json.errores?.dniDocente, JSON.stringify(r.json));
const asig = (await pedir("GET", `/admin/asignaciones?idCarrera=${idC}&idMateria=${idM}`)).json.find((a) => a.dniDocente === doc.dni);
verificar("CU35 lista con nombre del docente", asig && asig.docente, JSON.stringify(asig));
r = await pedir("POST", `/admin/asignaciones/${asig.id}/desactivacion`);
verificar("CU35 desactivar", r.estado === 204, JSON.stringify(r));

// ---- CU36 (multipart como el navegador)
const fd = new FormData();
fd.append("tipo", "CARRERAS");
fd.append("archivo", new Blob([`nombre\nCarrera importada ${Date.now()}\n\n`], { type: "text/csv" }), "carreras.csv");
r = await pedir("POST", "/admin/importaciones", { formulario: fd });
verificar("CU36 importar CSV multipart", r.estado === 200 && typeof r.json.filasRegistradas === "number" && Array.isArray(r.json.filasRechazadas), JSON.stringify(r));
console.log("    resumen:", JSON.stringify(r.json));
const fd2 = new FormData();
fd2.append("tipo", "DOCENTES");
fd2.append("archivo", new Blob(["dni,nombre\n1,a\n"], { type: "text/csv" }), "d.csv");
r = await pedir("POST", "/admin/importaciones", { formulario: fd2 });
verificar("CU36 columnas faltantes → 400 con errores.archivo", r.estado === 400 && r.json.errores?.archivo, JSON.stringify(r.json));
console.log("    ", r.json.mensaje, "|", r.json.errores?.archivo);

console.log(`\n${ok} correctas, ${mal} con error`);
process.exit(mal ? 1 : 0);
