import { Link } from 'react-router';
import { motion } from 'motion/react';

export function BookingConfirmationCard({ reserva, onNewBooking }) {
  const shortTime = (t) => (t ? t.slice(0, 5) : '');
  const managePath = `/turno/${reserva.tokenGestion}`;

  return (
    <motion.div
      initial={{ opacity: 0, scale: 0.97 }}
      animate={{ opacity: 1, scale: 1 }}
      transition={{ duration: 0.3, ease: [0.22, 1, 0.36, 1] }}
      className="bg-bg-surface border border-gold-primary/60 rounded-2xl p-6 shadow-2xl space-y-5"
    >
      <div className="text-center space-y-2">
        <div className="w-12 h-12 rounded-full bg-gold-primary/15 border border-gold-primary text-gold-primary mx-auto flex items-center justify-center">
          <svg className="w-6 h-6" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2.2}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M5 13l4 4L19 7" />
          </svg>
        </div>

        <span className="inline-block text-[11px] font-semibold uppercase tracking-[0.2em] text-gold-primary">
          {reserva.estado === 'PENDIENTE_PAGO' ? 'Reserva Pre-Agendada' : 'Turno Confirmado'}
        </span>
        <h2 className="font-serif text-3xl font-semibold text-text-primary">
          ¡Todo listo en {reserva.comercioNombre}!
        </h2>
        <p className="text-xs text-text-secondary">
          Guarda tu enlace único para consultar, reprogramar o cancelar tu turno.
        </p>
      </div>

      {/* Detalle del Turno */}
      <div className="bg-bg-elevated border border-border-subtle rounded-xl p-4 space-y-2.5 text-sm">
        <div className="flex justify-between">
          <span className="text-text-secondary">Servicio</span>
          <span className="font-semibold text-text-primary">{reserva.servicioNombre}</span>
        </div>
        <div className="flex justify-between">
          <span className="text-text-secondary">Profesional asignado</span>
          <span className="font-semibold text-gold-primary">{reserva.profesionalNombre}</span>
        </div>
        <div className="flex justify-between">
          <span className="text-text-secondary">Fecha y horario</span>
          <span className="font-medium text-text-primary tabular-nums">
            {reserva.fecha} · {shortTime(reserva.horaInicio)} a {shortTime(reserva.horaFin)} hs
          </span>
        </div>
        {Number(reserva.montoSena) > 0 && (
          <div className="flex justify-between pt-2 border-t border-border-subtle">
            <span className="text-text-secondary">Seña requerida</span>
            <span className="font-bold text-gold-primary">${reserva.montoSena}</span>
          </div>
        )}
      </div>

      {reserva.estado === 'PENDIENTE_PAGO' && (
        <div className="rounded-lg bg-amber-950/40 border border-gold-primary/40 px-3.5 py-2.5 text-xs text-amber-200">
          Tu horario está bloqueado temporalmente por 15 minutos hasta acreditar la seña.
        </div>
      )}

      {/* Acción principal: Ir a /turno/:token */}
      <div className="space-y-2.5 pt-1">
        <Link
          to={managePath}
          className="block w-full text-center rounded-xl bg-gold-primary hover:bg-gold-hover text-bg-base font-bold text-sm py-3.5 px-4 transition-colors"
        >
          Ver o gestionar mi turno
        </Link>

        <div className="bg-bg-base border border-border-subtle rounded-lg px-3 py-2 text-center">
          <span className="block text-[10px] uppercase tracking-wider text-text-secondary">
            Enlace directo de autogestión
          </span>
          <code className="text-xs text-gold-primary break-all">
            {window.location.origin}{managePath}
          </code>
        </div>

        <button
          type="button"
          onClick={onNewBooking}
          className="w-full py-2 text-xs text-text-secondary hover:text-text-primary transition-colors cursor-pointer"
        >
          Hacer otra reserva
        </button>
      </div>
    </motion.div>
  );
}