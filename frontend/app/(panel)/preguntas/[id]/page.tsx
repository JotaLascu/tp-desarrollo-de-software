"use client";

import { useParams } from "next/navigation";
import { PreguntaForm } from "@/components/PreguntaForm";

export default function EditarPregunta() {
  const { id } = useParams<{ id: string }>();
  return <PreguntaForm idPregunta={Number(id)} />;
}
