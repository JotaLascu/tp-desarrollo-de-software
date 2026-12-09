"use client";

interface Props {
  titulo: string;
  mensaje: string;
  confirmar?: string;
  procesando?: boolean;
  onConfirmar: () => void;
  onCancelar: () => void;
}

export function ConfirmDialog({ titulo, mensaje, confirmar = "Confirmar", procesando, onConfirmar, onCancelar }: Props) {
  return (
    <div className="modal-fondo" role="dialog" aria-modal="true" aria-label={titulo}>
      <div className="modal">
        <h2>{titulo}</h2>
        <p>{mensaje}</p>
        <div className="row" style={{ justifyContent: "flex-end" }}>
          <button className="secundario" onClick={onCancelar} disabled={procesando}>Cancelar</button>
          <button className="peligro" onClick={onConfirmar} disabled={procesando}>
            {procesando ? "Procesando..." : confirmar}
          </button>
        </div>
      </div>
    </div>
  );
}
