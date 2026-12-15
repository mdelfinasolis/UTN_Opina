"use client";

import { createContext, Fragment, use, useCallback, useContext, useMemo, useState, type ReactNode } from "react";
import { browser } from "react-dom";
import { guardarSesion, leerSesion } from "@/lib/sesionAlmacenada";
import type { SesionDTO } from "@/lib/tipos";

/** Lo que el contexto ofrece a las pantallas. */
interface ContextoSesion {
  /** Sesión abierta, o null. */
  sesion: SesionDTO | null;
  /** Guarda la sesión recibida al ingresar. */
  abrir: (s: SesionDTO) => void;
  /** Actualiza la sesión (por ejemplo, después del cambio de la contraseña inicial). */
  actualizar: (cambios: Partial<SesionDTO>) => void;
  /** Olvida la sesión en el navegador. */
  cerrar: () => void;
}

const Contexto = createContext<ContextoSesion | null>(null);

/**
 * Proveedor de la sesión. La sesión vive en `sessionStorage`, que solo existe en el navegador: por eso
 * el árbol se renderiza solo en el cliente (`use(browser())` dentro del `<Suspense>` del layout raíz).
 *
 * Con `cacheComponents`, Next.js deja montados (ocultos con `<Activity>`) los layouts y las rutas visitadas y conserva su
 * estado, incluso si cambia el usuario: sin esta clave, el botón "Cerrar sesión" quedaba deshabilitado para quien ingresara
 * después en la misma pestaña. La clave por token vuelve a crear el árbol al ingresar, cerrar o perder la sesión.
 */
export default function ProveedorSesion({ children }: { children: ReactNode }) {
  use(browser("La sesión se guarda en sessionStorage, que solo existe en el navegador."));
  const [sesion, setSesion] = useState<SesionDTO | null>(() => leerSesion());

  const abrir = useCallback((s: SesionDTO) => {
    guardarSesion(s);
    setSesion(s);
  }, []);

  const actualizar = useCallback((cambios: Partial<SesionDTO>) => {
    setSesion((actual) => {
      if (!actual) {
        return actual;
      }
      const nueva = { ...actual, ...cambios };
      guardarSesion(nueva);
      return nueva;
    });
  }, []);

  const cerrar = useCallback(() => {
    guardarSesion(null);
    setSesion(null);
  }, []);

  const valor = useMemo(() => ({ sesion, abrir, actualizar, cerrar }), [sesion, abrir, actualizar, cerrar]);
  return (
    <Contexto value={valor}>
      <Fragment key={sesion?.token ?? "sin-sesion"}>{children}</Fragment>
    </Contexto>
  );
}

/** @returns el contexto de la sesión */
export function useSesion(): ContextoSesion {
  const contexto = useContext(Contexto);
  if (!contexto) {
    throw new Error("useSesion se usa dentro de ProveedorSesion");
  }
  return contexto;
}
