// Maneja Chrome headless por el protocolo DevTools (sin dependencias): escribe con eventos de teclado reales, hace clic,
// navega y junta excepciones JS, console.error, respuestas 5xx y capturas de pantalla. Lo usa recorrido.mjs.
import { spawn } from "node:child_process";
import { writeFileSync, mkdirSync, mkdtempSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";

const CHROME = process.env.CHROME ?? "C:/Program Files/Google/Chrome/Application/chrome.exe";
// Carpeta de trabajo: perfil descartable de Chrome y capturas (no toca el perfil del usuario).
const DIR = process.argv[2] ?? mkdtempSync(join(tmpdir(), "utn-opina-navegador-"));
console.log(`capturas en ${DIR}/capturas`);
const ORIGEN = process.env.ORIGEN ?? "http://localhost:3001";
const PUERTO = 9333;
mkdirSync(`${DIR}/capturas`, { recursive: true });

const chrome = spawn(CHROME, ["--headless=new", `--remote-debugging-port=${PUERTO}`, `--user-data-dir=${DIR}/perfil`,
  "--no-first-run", "--no-default-browser-check", "--disable-extensions", "--window-size=1280,900",
  // Solo para probar el despliegue local con el certificado autofirmado de deploy/generar-certificado.sh.
  ...(process.env.IGNORAR_CERTIFICADO === "1" ? ["--ignore-certificate-errors"] : []), "about:blank"], { stdio: "ignore" });
const espera = (ms) => new Promise((r) => setTimeout(r, ms));

let lista;
for (let i = 0; i < 40; i++) { try { lista = await (await fetch(`http://127.0.0.1:${PUERTO}/json/list`)).json(); if (lista.length) break; } catch {} await espera(250); }
const pagina = lista.find((t) => t.type === "page");
const ws = new WebSocket(pagina.webSocketDebuggerUrl);
await new Promise((r) => ws.addEventListener("open", r));
let n = 0; const pendientes = new Map();
const problemas = [];
ws.addEventListener("message", (ev) => {
  const m = JSON.parse(ev.data);
  if (m.id && pendientes.has(m.id)) { pendientes.get(m.id)(m); pendientes.delete(m.id); return; }
  if (m.method === "Runtime.exceptionThrown") problemas.push(`excepción JS: ${m.params.exceptionDetails.exception?.description ?? m.params.exceptionDetails.text}`);
  if (m.method === "Runtime.consoleAPICalled" && m.params.type === "error") problemas.push(`console.error: ${m.params.args.map((a) => a.value ?? a.description).join(" ")}`);
  if (m.method === "Network.responseReceived" && m.params.response.status >= 500) problemas.push(`HTTP ${m.params.response.status} ${m.params.response.url}`);
  if (m.method === "Network.loadingFailed" && !m.params.canceled) problemas.push(`fallo de red: ${m.params.errorText}`);
});
const cdp = (method, params = {}) => new Promise((res, rej) => { const id = ++n; pendientes.set(id, (m) => m.error ? rej(new Error(`${method}: ${m.error.message}`)) : res(m.result)); ws.send(JSON.stringify({ id, method, params })); });
await cdp("Runtime.enable"); await cdp("Network.enable"); await cdp("Page.enable");

const evaluar = async (expr) => (await cdp("Runtime.evaluate", { expression: expr, awaitPromise: true, returnByValue: true })).result.value;
const texto = () => evaluar("document.body.innerText");
async function esperarTexto(re, ms = 10000) { const fin = Date.now() + ms; while (Date.now() < fin) { const t = await texto(); if (re.test(t)) return t; await espera(200); } return null; }
async function ir(ruta) { await cdp("Page.navigate", { url: ORIGEN + ruta }); await espera(400); }
// Escribe en el campo cuya etiqueta contiene el texto, como lo hace un usuario (eventos de teclado reales).
async function escribir(etiqueta, valor) {
  const ok = await evaluar(`(() => { const l = [...document.querySelectorAll('label')].find(l => l.checkVisibility() && l.textContent.trim().startsWith(${JSON.stringify(etiqueta)}));
    const c = l && (l.control || l.querySelector('input,select,textarea') || document.getElementById(l.htmlFor)); if (!c) return false; c.focus(); c.select?.(); return true; })()`);
  if (!ok) throw new Error(`no encontré el campo «${etiqueta}»`);
  await cdp("Input.insertText", { text: valor });
}
async function elegir(etiqueta, textoOpcion) {
  const ok = await evaluar(`(() => { const l = [...document.querySelectorAll("label")].find(l => l.textContent.trim().startsWith(${JSON.stringify(etiqueta)}));
    const s = l && (l.control || l.querySelector("select")); if (!s) return false; const o = [...s.options].find(o => o.text.startsWith(${JSON.stringify(textoOpcion)})); if (!o) return false;
    Object.getOwnPropertyDescriptor(HTMLSelectElement.prototype, "value").set.call(s, o.value); s.dispatchEvent(new Event("change", { bubbles: true })); return true; })()`);
  if (!ok) throw new Error(`no encontré la opción «${textoOpcion}» en «${etiqueta}»`);
}
async function clic(textoBoton) {
  const ok = await evaluar(`(() => { const b = [...document.querySelectorAll('button,a')].find(b => b.textContent.trim() === ${JSON.stringify(textoBoton)} && !b.disabled && b.checkVisibility()); if (!b) return false; b.click(); return true; })()`);
  if (!ok) throw new Error(`no encontré el botón «${textoBoton}»`);
}
async function captura(nombre) { const { data } = await cdp("Page.captureScreenshot", { format: "png" }); writeFileSync(`${DIR}/capturas/${nombre}.png`, Buffer.from(data, "base64")); }

let ok = 0, mal = 0;
function verificar(desc, cond, extra = "") { cond ? ok++ : mal++; console.log(`${cond ? "OK " : "MAL"} ${desc}${cond ? "" : "  → " + String(extra).slice(0, 300)}`); }
function sinProblemas(desc) { verificar(`${desc}: sin errores JS ni respuestas 5xx`, problemas.length === 0, problemas.join(" | ")); problemas.length = 0; }

export { elegir, cdp, evaluar, texto, esperarTexto, ir, escribir, clic, captura, verificar, sinProblemas, espera, ORIGEN };
export async function terminar() { ws.close(); chrome.kill(); console.log(`\n${ok} correctas, ${mal} con error`); await espera(500); process.exit(mal ? 1 : 0); }
