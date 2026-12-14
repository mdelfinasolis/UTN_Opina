// Genera lib/mensajes.ts a partir de api/src/main/java/utnopina/servicios/Mensajes.java, para que el
// frontend muestre exactamente los mismos textos de las fichas que la API.
// Uso (desde frontend/): npm run mensajes
import { readFileSync, writeFileSync } from "node:fs";

const origen = new URL("../../api/src/main/java/utnopina/servicios/Mensajes.java", import.meta.url);
const destino = new URL("../lib/mensajes.ts", import.meta.url);
const java = readFileSync(origen, "utf8");
// El javadoc no puede cruzar un "*/": así no se toma el comentario de la clase como el de la primera constante.
const constante = /\/\*\*((?:(?!\*\/)[\s\S])*)\*\/\s*public static final String (\w+)\s*=([\s\S]*?);/g;

let salida = `/**
 * Textos de las fichas de CU y de validación, generados desde \`api/src/main/java/utnopina/servicios/Mensajes.java\`
 * con \`npm run mensajes\`, para que el frontend muestre exactamente los mismos mensajes que la API (RNF12).
 * No se edita a mano: si cambia un texto, se cambia en la API y se vuelve a generar.
 */
export const MENSAJES = {
`;
let cantidad = 0;
for (const [, doc, nombre, valor] of java.matchAll(constante)) {
  const comentario = doc.replace(/\s*\*\s?/g, " ").trim().replaceAll("*/", "* /");
  const texto = [...valor.matchAll(/"((?:[^"\\]|\\.)*)"/g)].map((p) => p[1]).join("");
  salida += `  /** ${comentario} */\n  ${nombre}: ${JSON.stringify(JSON.parse(`"${texto}"`))},\n`;
  cantidad++;
}
salida += "} as const;\n";
writeFileSync(destino, salida);
console.log(`lib/mensajes.ts: ${cantidad} mensajes`);
