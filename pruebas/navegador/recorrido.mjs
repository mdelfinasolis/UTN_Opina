// Prueba de la etapa 10: recorre el frontend en un navegador real (Chrome headless) como lo haría un usuario.
// Alumno: validaciones e ingreso (CU02), CU07/CU08 con y sin mínimo de 3 opiniones (RNF15), carga de una opinión (CU10)
// y su flujo alternativo, CU12 con cancelación, cierre de sesión (CU04) y cambio de usuario en la misma pestaña.
// Administrador: primer ingreso con cambio de contraseña inicial y todas las pantallas del panel; restricción por rol.
// Falla si una pantalla lanza una excepción JS, escribe console.error o recibe un 5xx.
//
// Uso (con la base recién cargada: schema.sql + seed.sql, y el frontend compilado contra esa API):
//   ORIGEN=http://localhost:3000 node pruebas/navegador/recorrido.mjs [carpeta-de-trabajo]
// Variables: ORIGEN (frontend), CHROME (ruta del ejecutable de Chrome o Edge),
// IGNORAR_CERTIFICADO=1 para el despliegue local con certificado autofirmado (ORIGEN=https://localhost:8443).
import { elegir, evaluar, texto, esperarTexto, ir, escribir, clic, captura, verificar, sinProblemas, espera, terminar } from "./cdp.mjs";

async function esperarRuta(ruta, ms = 10000) { const fin = Date.now() + ms; while (Date.now() < fin) { if ((await evaluar("location.pathname")) === ruta) { await espera(800); return true; } await espera(150); } return false; }
const firma = () => evaluar(`[...document.querySelectorAll("[role=radiogroup]")].filter(g => g.checkVisibility()).map(g => [...g.querySelectorAll("[role=radio]")].findIndex(r => r.getAttribute("aria-checked") === "true")).join(",")`);
// Espera a que el cuestionario (7 radiogroups) termine de hidratarse, en vez de una espera fija.
async function esperarFirma(ms = 6000) { const fin = Date.now() + ms; let f = ""; while (Date.now() < fin) { f = await firma(); if (f.split(",").length === 7) return f; await espera(150); } return f; }
const pick = (sel, i = 0) => evaluar(`(() => { const b = [...document.querySelectorAll(${JSON.stringify(sel)})].filter(b => !b.disabled && b.checkVisibility()); if (!b[${i}]) return null; const t = b[${i}].innerText; b[${i}].click(); return t; })()`);

try {
  // ---------- Alumno: validación y credenciales incorrectas
  await ir("/");
  verificar("inicio muestra el formulario de ingreso", !!(await esperarTexto(/Ingresá con tu legajo y tu contraseña/)));
  await clic("Ingresar");
  let t = await esperarTexto(/obligatori|Ingres(á|a) tu/i, 3000);
  verificar("ingresar vacío muestra errores de campo sin llamar a la API", !!t, (await texto()).slice(0, 300));
  await escribir("Legajo", "24817"); await escribir("Contraseña", "Incorrecta1");
  await clic("Ingresar");
  t = await esperarTexto(/incorrect/i);
  verificar("contraseña errónea muestra el mensaje de la API", !!t, (await texto()).slice(0, 300));
  await captura("01-ingreso-error");
  sinProblemas("pantalla de ingreso");

  // ---------- Alumno: ingreso real
  await ir("/");
  await esperarTexto(/Ingresá con tu legajo y tu contraseña/);
  await escribir("Legajo", "24817"); await escribir("Contraseña", "Camila2026");
  await clic("Ingresar");
  verificar("ingreso de Camila redirige al área del alumno", await esperarRuta("/opiniones"), await evaluar("location.pathname"));
  await espera(1200); await captura("02-alumno-opiniones");
  sinProblemas("/opiniones");

  // CU07/CU08 por la interfaz: carrera → año → materia → Ver valoración
  await esperarTexto(/Consultá materias/);
  await elegir("Carrera", "Ingeniería en Sistemas de Información");
  await espera(1500);
  let abierto = null;
  for (let i = 0; i < 5 && !abierto; i++) {
    await evaluar(`(() => { const b = [...document.querySelectorAll("button")].filter(b => /año/i.test(b.innerText) && !b.disabled); b[${i}]?.click(); })()`);
    await espera(500);
    abierto = await evaluar(`(() => { const b = [...document.querySelectorAll("li button")].find(b => b.innerText.includes("Bases de Datos")); if (!b) return null; b.click(); return true; })()`);
  }
  verificar("CU07 elegir carrera, año y materia (Bases de Datos)", !!abierto, (await texto()).slice(0, 400));
  t = await esperarTexto(/Ver valoración/);
  verificar("CU07 muestra los docentes de la materia", !!t, (await texto()).slice(0, 400));
  await captura("03-alumno-docentes-materia");
  const conScoring = await evaluar(`(() => { const b = [...document.querySelectorAll("button")].filter(b => b.innerText.trim() === "Ver valoración").find(b => /\\d,\\d/.test(b.parentElement.innerText)); if (!b) return null; b.click(); return b.parentElement.innerText.split("\\n").find(l => l.includes(",")); })()`);
  verificar("CU07 hay un docente con 3 o más opiniones en Bases de Datos", !!conScoring);
  await esperarRuta("/opiniones/valoracion");
  t = await esperarTexto(/Scoring general/);
  verificar(`CU08 Ver valoración muestra el scoring general y el detalle (${conScoring})`, !!t && (await evaluar("location.search")).includes("docente="), (await texto()).slice(0, 400));
  await espera(800); await captura("03-alumno-valoracion-completa");
  await clic("← Volver a la materia").catch(async () => { await evaluar("history.back()"); });
  await esperarRuta("/opiniones");
  await esperarTexto(/Ver valoración/);
  const sinScoring = await evaluar(`(() => { const b = [...document.querySelectorAll("button")].filter(b => b.innerText.trim() === "Ver valoración").find(b => !/\\d,\\d/.test(b.parentElement.innerText)); if (!b) return null; b.click(); return true; })()`);
  if (sinScoring) {
    await esperarRuta("/opiniones/valoracion");
    t = await esperarTexto(/no hay suficientes opiniones/i);
    verificar("CU08 con menos de 3 opiniones no muestra valoración (RNF15)", !!t && !/Scoring general/.test(await texto()), (await texto()).slice(0, 400));
  }
  await espera(800); await captura("03-alumno-valoracion");
  sinProblemas("CU07/CU08 por la interfaz");
  await ir("/opiniones/valoracion");
  await espera(1500);
  verificar("/opiniones/valoracion sin parámetros vuelve a /opiniones", (await evaluar("location.pathname")) === "/opiniones", await evaluar("location.pathname"));
  sinProblemas("valoración sin parámetros");

  for (const [ruta, re] of [["/mis-opiniones", /opini/i], ["/usuario", /24817|Camila/i]]) {
    await ir(ruta);
    const ok = await esperarTexto(re);
    await espera(1000);
    verificar(`${ruta} carga con la sesión`, !!ok && (await evaluar("location.pathname")) === ruta, (await texto()).slice(0, 300));
    await captura(`03-alumno${ruta.replaceAll("/", "-")}`);
    sinProblemas(ruta);
  }

  // ---------- Alumno: cargar una opinión completa por la interfaz (CU de carga)
  await ir("/cargar");
  await esperarTexto(/materia|cursando|opini/i); await espera(1500);
  const antes = await texto();
  const materia = await pick("button.pick");
  if (!materia) {
    verificar("cargar: hay materias para opinar o un mensaje claro", /no ten|ya opinaste|no hay/i.test(antes), antes.slice(0, 400));
  } else {
    await espera(1500);
    const docente = await pick("button.pick");
    verificar(`cargar: elegir materia (${materia.split("\n")[0]}) muestra docentes`, !!docente, (await texto()).slice(0, 400));
    await espera(1500);
    await captura("04-cuestionario");
    const grupos = await evaluar(`(() => { const g = [...document.querySelectorAll('[role=radiogroup]')]; g.forEach(r => { const o = r.querySelectorAll('[role=radio]'); o[o.length - 1].click(); }); return g.length; })()`);
    verificar("cuestionario con 7 preguntas", grupos === 7, grupos);
    await espera(300);
    await clic("Guardar opinión");
    t = await esperarTexto(/registr|guard|éxito|gracias/i);
    verificar("guardar opinión muestra confirmación", !!t, (await texto()).slice(0, 400));
    await captura("05-opinion-guardada");
    sinProblemas("carga de opinión");
    await ir("/mis-opiniones");
    await esperarTexto(/opini/i); await espera(1500);
    const mis = await texto();
    verificar("la opinión nueva aparece en Mis opiniones", mis.includes(materia.split("\n")[0].trim()), mis.slice(0, 500));
    await captura("06-mis-opiniones");
    sinProblemas("/mis-opiniones tras cargar");
    // Flujo alternativo: la misma materia y el mismo docente otra vez
    await ir("/cargar"); await esperarTexto(/Cargar opinión/); await espera(1500);
    await evaluar(`[...document.querySelectorAll("button.pick")].find(b => b.innerText.includes(${JSON.stringify(materia.split("\n")[0].trim())}))?.click()`);
    await espera(1500);
    await evaluar(`[...document.querySelectorAll("button.pick")].find(b => b.innerText.includes(${JSON.stringify(docente.split("\n")[0].trim())}))?.click()`);
    t = await esperarTexto(/Ya registraste una opinión/);
    verificar("misma materia y docente: avisa que ya hay una opinión y ofrece Mis opiniones", !!t, (await texto()).slice(0, 400));
    await captura("06b-opinion-repetida");
    sinProblemas("opinión repetida");

    // CU12: cambiar una respuesta, cancelar y volver a entrar (todo con clics: navegación del lado del cliente)
    await clic("Aceptar").catch(() => {});
    await clic("Mis opiniones"); await esperarRuta("/mis-opiniones"); await espera(1500);
    await evaluar(`[...document.querySelectorAll("button:not([aria-expanded])")].find(b => b.checkVisibility() && b.querySelectorAll(":scope > span").length === 2)?.click()`);
    await esperarTexto(/Modificar/);
    await clic("Modificar");
    const f0 = await esperarFirma();
    await evaluar(`(() => { const g = [...document.querySelectorAll("[role=radiogroup]")].find(g => g.checkVisibility()); [...g.querySelectorAll("[role=radio]")].find(r => r.getAttribute("aria-checked") !== "true").click(); })()`);
    await espera(300);
    const f1 = await firma();
    verificar(`CU12 el cuestionario viene precargado (${f0}) y la respuesta cambia (${f1})`, f0.split(",").length === 7 && !f0.includes("-1") && f0 !== f1, `${f0} / ${f1}`);
    await clic("Cancelar"); await esperarRuta("/mis-opiniones"); await esperarTexto(/Modificar/);
    await clic("Modificar");
    const f2 = await esperarFirma();
    verificar("CU12 al volver a entrar muestra lo guardado, no el cambio cancelado", f2 === f0, `guardado ${f0}, se ve ${f2}`);
    await captura("06c-modificar-reingreso");
    await clic("Cancelar"); await esperarRuta("/mis-opiniones");
    sinProblemas("modificar y cancelar");
  }

  // Cambio de usuario en la misma pestaña: Camila deja una carga a medias y entra Federico
  await clic("Cargar opinión"); await esperarRuta("/cargar"); await espera(1500);
  const aMedias = await pick("button.pick");
  await espera(1200);
  verificar("Camila deja una carga a medias (materia elegida)", !!aMedias && /Cambiar materia/.test(await texto()), (await texto()).slice(0, 300));
  await clic("Cerrar sesión"); await esperarRuta("/"); await esperarTexto(/Ingresá con tu legajo y tu contraseña/);
  await escribir("Legajo", "23410"); await escribir("Contraseña", "Opina2026"); await clic("Ingresar");
  verificar("ingreso de Agustina en la misma pestaña", await esperarRuta("/opiniones"));
  await clic("Cargar opinión"); await esperarRuta("/cargar"); await espera(1500);
  const vista = await texto();
  verificar("Agustina no ve la carga que dejó Camila ni su nombre", !/Cambiar materia/.test(vista) && !/Camila/.test(vista) && /Agustina/.test(vista), vista.slice(0, 400));
  verificar("Agustina puede cerrar su sesión (botón habilitado)", await evaluar(`[...document.querySelectorAll("button")].some(b => b.checkVisibility() && b.textContent.trim() === "Cerrar sesión" && !b.disabled)`));
  await captura("06d-cambio-de-usuario");
  sinProblemas("cambio de usuario");

  await clic("Cerrar sesión");
  t = await esperarTexto(/Ingresá con tu legajo y tu contraseña/);
  verificar("cerrar sesión vuelve al ingreso", !!t);
  await ir("/mis-opiniones");
  await espera(1500);
  verificar("sin sesión, /mis-opiniones redirige al inicio", (await evaluar("location.pathname")) === "/", await evaluar("location.pathname"));
  sinProblemas("cierre de sesión");

  // ---------- Administrador
  await ir("/admin");
  await esperarTexto(/Acceso administrador/);
  await escribir("Usuario", "admin.opina"); await escribir("Contraseña", "Inicial2026");
  await clic("Ingresar");
  t = await esperarTexto(/Nueva contraseña/);
  verificar("primer ingreso del admin pide cambiar la contraseña inicial", !!t, (await texto()).slice(0, 300));
  await escribir("Nueva contraseña", "Admin2026"); await escribir("Confirmación de nueva contraseña", "Admin2026");
  await captura("07-admin-contrasena-inicial");
  await clic("Confirmar");
  verificar("ingreso admin redirige a /admin/alumnos", await esperarRuta("/admin/alumnos"), await evaluar("location.pathname"));
  sinProblemas("ingreso admin");
  for (const ruta of ["alumnos", "carreras", "materias", "docentes", "asociaciones", "materias-en-curso", "asignaciones", "importar"]) {
    await ir(`/admin/${ruta}`);
    await espera(2000);
    const tx = await texto();
    verificar(`/admin/${ruta} carga con contenido`, (await evaluar("location.pathname")) === `/admin/${ruta}` && tx.length > 150 && !/error inesperado/i.test(tx), tx.slice(0, 300));
    await captura(`07-admin-${ruta}`);
    sinProblemas(`/admin/${ruta}`);
  }
  await ir("/admin/carreras"); await espera(2000);
  verificar("admin/carreras lista las carreras del seed", /Sistemas de Informaci/.test(await texto()));
  await ir("/opiniones"); await espera(1500);
  verificar("el admin no entra al área del alumno", (await evaluar("location.pathname")) !== "/opiniones", await evaluar("location.pathname"));
  sinProblemas("restricción de rol");
} catch (e) {
  verificar(`recorrido interrumpido: ${e.message}`, false, (await texto().catch(() => "")).slice(0, 400));
  await captura("zz-error").catch(() => {});
}
await terminar();
