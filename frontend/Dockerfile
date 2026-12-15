# Imagen del frontend de UTN Opina (diagrama de despliegue: contenedor "frontend", Node.js 20 LTS, puerto 3000).
# .env.production fija NEXT_PUBLIC_API_URL=/api: el navegador llama a la API a través del proxy Nginx.
# Compilación en dos etapas: la primera instala y compila; la final solo lleva el servidor standalone de Next.js.
FROM node:20-alpine AS compilacion
WORKDIR /app
ENV NEXT_TELEMETRY_DISABLED=1 NEXT_OUTPUT=standalone
# Las dependencias quedan en su propia capa: si solo cambia el código, no se vuelven a instalar.
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

FROM node:20-alpine
WORKDIR /app
ENV NODE_ENV=production NEXT_TELEMETRY_DISABLED=1 PORT=3000 HOSTNAME=0.0.0.0
COPY --from=compilacion --chown=node:node /app/.next/standalone ./
COPY --from=compilacion --chown=node:node /app/.next/static ./.next/static
COPY --from=compilacion --chown=node:node /app/public ./public
USER node
EXPOSE 3000
CMD ["node", "server.js"]
