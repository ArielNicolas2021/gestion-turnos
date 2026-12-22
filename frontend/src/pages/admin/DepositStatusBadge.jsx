const formatMonto = (monto) =>
  Number(monto).toLocaleString('es-AR', {
    minimumFractionDigits: 0,
    maximumFractionDigits: 2,
  });

export function DepositStatusBadge({ montoSena, estadoPago }) {
  const monto = Number(montoSena || 0);
  if (monto <= 0 || !estadoPago) return null;

  const config = {
    APROBADO: {
      label: `Seña Pagada $${formatMonto(monto)}`,
      className: 'bg-emerald-950/60 border-emerald-500/40 text-emerald-300',
    },
    PENDIENTE: {
      label: 'Esperando Pago',
      className: 'bg-amber-950/60 border-gold-primary/50 text-gold-primary',
    },
    RETENIDO: {
      label: 'Seña Retenida',
      className: 'bg-red-950/60 border-red-500/40 text-red-300',
    },
    APLICADO_A_REPROGRAMACION: {
      label: `Saldo a Favor $${formatMonto(monto)}`,
      className: 'bg-sky-950/60 border-sky-500/40 text-sky-300',
    },
  };

  const badge = config[estadoPago];
  if (!badge) return null;

  return (
    <span
      className={`inline-flex items-center text-[10px] font-semibold px-2 py-0.5 rounded-full border ${badge.className}`}
    >
      {badge.label}
    </span>
  );
}