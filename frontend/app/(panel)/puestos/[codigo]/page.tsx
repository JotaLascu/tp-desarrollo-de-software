"use client";

import { useParams } from "next/navigation";
import { PuestoForm } from "@/components/PuestoForm";

export default function EditarPuesto() {
  const { codigo } = useParams<{ codigo: string }>();
  return <PuestoForm codigo={decodeURIComponent(codigo)} />;
}
