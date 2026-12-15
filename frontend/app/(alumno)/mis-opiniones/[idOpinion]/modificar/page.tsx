"use client";

import Link from "next/link";
import { useParams, useRouter, useSearchParams } from "next/navigation";
import { useEffect, useState } from "react";
import Cuestionario from "@/components/Cuestionario";
import { Cargando } from "@/components/ui";
import { mensajeDe, pedir } from "@/lib/api";
import { deRespuestasDTO } from "@/lib/cuestionario";
import { MENSAJES } from "@/lib/mensajes";
import { dejarAviso } from "@/lib/sesionAlmacenada";
import type { OpinionPropiaDTO, RespuestaDTO } from "@/lib/tipos";

/** CU12 Modificar opinión propia: el cuestionario precargado con las respuestas registradas. */
export default function ModificarOpinion() {
  const { bfcacheId } = useRouter();
  const { idOpinion } = useParams<{ idOpinion: string }>();
  const idCarrera = useSearchParams().get("carrera") ?? "";
  // Next.js conserva el estado de las rutas visitadas (cacheComponents). Con esta clave cada entrada desde Mis opiniones
  // (push) arranca de las respuestas guardadas, no de cambios cancelados; atrás/adelante del navegador sí los restaura.
  return <FormularioModificacion key={`${bfcacheId}-${idOpinion}-${idCarrera}`} idOpinion={idOpinion} idCarrera={idCarrera} />;
}

function FormularioModificacion({ idOpinion, idCarrera }: { idOpinion: string; idCarrera: string }) {
  const router = useRouter();
  const [opinion, setOpinion] = useState<OpinionPropiaDTO | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    pedir<OpinionPropiaDTO[]>("/mis-opiniones", { parametros: { idCarrera } })
      .then((lista) => {
        const o = lista.find((x) => String(x.idOpinion) === idOpinion);
        if (!o) {
          setError(MENSAJES.OPINION_NO_ENCONTRADA);
        } else if (!o.modificable) {
          setError(MENSAJES.OPINION_NO_MODIFICABLE);
        } else {
          setOpinion(o);
        }
      })
      .catch((e) => setError(mensajeDe(e)));
  }, [idCarrera, idOpinion]);

  const volver = (aviso: string) => {
    dejarAviso(aviso);
    router.push(`/mis-opiniones?carrera=${idCarrera}&opinion=${idOpinion}`);
  };

  const guardar = async (respuestas: RespuestaDTO[]) => {
    await pedir("/mis-opiniones", {
      metodo: "PUT",
      cuerpo: { idOpinion: Number(idOpinion), dniDocente: null, idCarrera: null, idMateria: null, respuestas },
    });
    volver(MENSAJES.OPINION_MODIFICADA);
  };

  return (
    <section style={{ display: "flex", flexDirection: "column", gap: 24, maxWidth: 860, width: "100%", margin: "0 auto" }}>
      <div className="encabezado">
        <div>
          <h1>Modificar opinión</h1>
          <p>Cambiá las respuestas que quieras. Las demás se mantienen.</p>
        </div>
      </div>
      {error && (
        <div className="vacio" style={{ display: "flex", flexDirection: "column", gap: 16, alignItems: "center" }}>
          <span role="alert">{error}</span>
          <Link href={`/mis-opiniones?carrera=${idCarrera}`} className="btn">
            Aceptar
          </Link>
        </div>
      )}
      {!error && !opinion && <Cargando />}
      {opinion && (
        <Cuestionario
          contexto={`${opinion.materia} · ${opinion.docente}`}
          inicial={deRespuestasDTO(opinion.respuestas)}
          etiquetaGuardar="Guardar cambios"
          onGuardar={guardar}
          onCancelar={() => volver(MENSAJES.MODIFICACION_OPINION_CANCELADA)}
        />
      )}
    </section>
  );
}
