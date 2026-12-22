import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router';
import { motion, AnimatePresence } from 'motion/react';
import { publicTurnoService } from '../../services/publicTurnoService';
import { RescheduleModal } from '../../components/booking/RescheduleModal';

const shortTime = (t) => (t ? t.slice(0, 5) : '');

const formatMonto = (monto) =>
  Number(monto || 0).toLocaleString('es-AR', {
    minimumFractionDigits: 0,
    maximumFractionDigits: 2,
  });

const PAGO_BADGES = {
  APROBADO: {
    label: 'Seña Pagada',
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
    label: 'Trasladada / Saldo a Favor',
    className: 'bg-sky-950/60 border-sky-500/40 text-sky-300',
  },
};

export default function ManageAppointmentPage() {
  const { token } = useParams();
  const [turno, setTurno] = useState(null);
  const [loading, setLoading] = useState(true);
  const [confirmingCancel, setConfirmingCancel] = useState(false);
  const [canceling, setCanceling] = useState(false);
  const [cancelResult, setCancelResult] = useState(null);
  const [rescheduleOpen, setRescheduleOpen] = useState(false);
  const [rescheduleMsg, setRescheduleMsg] = useState('');
  const [error, setError] = useState('');

  const loadDetalle = () => {
    if (!token) return;
    setLoading(true);
    publicTurnoService
      .getDetalle(token)
      .then((data) => setTurno(data))
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadDetalle();
  }, [token]);

  const handleConfirmCancel = async () => {
    setCanceling(true);
    setError('');
    try {
      const res = await publicTurnoService.cancelar(token);
      setCancelResult(res);
      setConfirmingCancel(false);
    } catch (err) {
      setError(err.message);
    } finally {
      setCanceling(false);
    }
  };

  const handleRescheduleSuccess = () => {
    setRescheduleMsg('¡Listo! Tu turno fue reprogramado y tu seña se mantuvo aplicada.');
    loadDetalle();
  };

  if (loading) {
    return (
      <div className="min-h-screen bg-bg-base flex items-center justify-center px-4">
        <p className="text-sm text-text-secondary">Cargando detalles de tu turno...</p>
      </div>
    );
  }

  if (error && !turno) {
    return (
      <div className="min-h-screen bg-bg-base flex items-center justify-center px-4">
        <div className="max-w-md w-full bg-bg-surface border border-red-500/40 rounded-2xl p-6 text-center space-y-3">
          <h1 className="font-serif text-2xl text-text-primary">No encontramos el turno</h1>
          <p className="text-xs text-red-200">{error}</p>
        </div>
      </div>
    );
  }

  const estadoActual = cancelResult?.estadoTurno || turno.estadoTurno;
  const estadoPagoActual = cancelResult?.estadoSena || turno.estadoPago;
  const pagoBadge = PAGO_BADGES[estadoPagoActual];
  const esCancelable = turno.puedeCancelar && !cancelResult && estadoActual !== 'CANCELADO';
  const esReprogramable =
    Boolean(turno.puedeReprogramar) && !cancelResult && estadoActual !== 'CANCELADO';
  const pierdeSena = Number(turno.montoSena) > 0 && !turno.conservaSenaSiCancelaAhora;

  return (
    <div className="min-h-screen bg-bg-base text-text-primary py-8 px-4 flex items-center justify-center">
      <motion.div
        initial={{ opacity: 0, y: 12 }}
        animate={{ opacity: 1, y: 0 }}
        className="w-full max-w-md bg-bg-surface border border-border-subtle rounded-2xl p-6 shadow-2xl space-y-5"
      >
        <div className="text-center border-b border-border-subtle pb-4">
          <span className="text-[11px] font-semibold uppercase tracking-[0.2em] text-gold-primary">
            Gestión de Reserva
          </span>
          <h1 className="font-serif text-3xl font-semibold text-text-primary mt-1">
            {turno.comercioNombre}
          </h1>
          <span
            className={`inline-block mt-2 text-[11px] font-bold uppercase tracking-wider px-3 py-1 rounded-full border ${estadoActual === 'CONFIRMADO'
                ? 'bg-emerald-950/60 border-emerald-500/40 text-emerald-300'
                : estadoActual === 'CANCELADO'
                  ? 'bg-red-950/50 border-red-500/40 text-red-300'
                  : 'bg-amber-950/60 border-gold-primary/50 text-gold-primary'
              }`}
          >
            {estadoActual?.replace('_', ' ')}
          </span>
        </div>

        {error && (
          <div role="alert" className="rounded-xl bg-red-950/50 border border-red-500/40 px-4 py-3 text-xs text-red-200">
            {error}
          </div>
        )}

        {rescheduleMsg && (
          <div role="status" className="rounded-xl bg-emerald-950/40 border border-emerald-500/40 px-4 py-3 text-xs text-emerald-200">
            {rescheduleMsg}
          </div>
        )}

        {cancelResult && (
          <motion.div
            initial={{ opacity: 0, scale: 0.97 }}
            animate={{ opacity: 1, scale: 1 }}
            className={`rounded-xl p-4 border text-xs space-y-1.5 ${cancelResult.senaConservadaAFavor
                ? 'bg-emerald-950/40 border-emerald-500/40 text-emerald-200'
                : 'bg-amber-950/40 border-amber-500/40 text-amber-200'
              }`}
          >
            <p className="font-bold text-sm">Turno Cancelado</p>
            <p>{cancelResult.mensajeResultado}</p>
          </motion.div>
        )}

        {/* Tarjeta con Datos de la Cita */}
        <div className="bg-bg-elevated border border-border-subtle rounded-xl p-4 space-y-2.5 text-sm">
          <div className="flex justify-between">
            <span className="text-text-secondary">Cliente</span>
            <span className="font-medium text-text-primary">{turno.clienteNombre}</span>
          </div>
          <div className="flex justify-between">
            <span className="text-text-secondary">Servicio</span>
            <span className="font-semibold text-text-primary">{turno.servicioNombre}</span>
          </div>
          <div className="flex justify-between">
            <span className="text-text-secondary">Profesional</span>
            <span className="font-semibold text-gold-primary">{turno.profesionalNombre}</span>
          </div>
          <div className="flex justify-between">
            <span className="text-text-secondary">Fecha y Hora</span>
            <span className="font-medium text-text-primary tabular-nums">
              {turno.fecha} · {shortTime(turno.horaInicio)} a {shortTime(turno.horaFin)} hs
            </span>
          </div>
          <div className="flex justify-between pt-2 border-t border-border-subtle">
            <span className="text-text-secondary">Valor Total</span>
            <span className="font-medium text-text-primary">${formatMonto(turno.precioTotal)}</span>
          </div>

          {Number(turno.montoSena) > 0 && (
            <div className="flex items-center justify-between gap-2">
              <span className="text-text-secondary">
                Seña (${formatMonto(turno.montoSena)})
              </span>
              {pagoBadge ? (
                <span
                  className={`inline-flex items-center text-[10px] font-semibold px-2.5 py-0.5 rounded-full border ${pagoBadge.className}`}
                >
                  {pagoBadge.label}
                </span>
              ) : (
                <span className="font-bold text-gold-primary">{estadoPagoActual}</span>
              )}
            </div>
          )}
        </div>

        {/* Cartel de advertencia si está dentro de las 24 hs */}
        {esCancelable && pierdeSena && (
          <div
            role="alert"
            className="rounded-xl bg-amber-950/50 border border-amber-500/60 p-3.5 text-xs text-amber-200 space-y-1"
          >
            <p className="font-bold text-amber-300 flex items-center gap-1.5">
              <span>⚠</span> Cancelación dentro de las {turno.horasMinimasCancelacion} hs previas
            </p>
            <p>
              Al faltar menos de {turno.horasMinimasCancelacion} horas para tu cita, si cancelas ahora{' '}
              <strong className="text-white">perderás la seña de ${formatMonto(turno.montoSena)}</strong> y quedará retenida por el comercio.
            </p>
          </div>
        )}

        {/* Acciones: Reprogramar (solo si puedeReprogramar === true) y Cancelar */}
        <div className="space-y-2.5 pt-1">
          {esReprogramable && (
            <motion.button
              type="button"
              whileTap={{ scale: 0.98 }}
              onClick={() => setRescheduleOpen(true)}
              className="w-full rounded-xl bg-gold-primary hover:bg-gold-hover text-bg-base font-bold text-sm py-3 px-4 transition-colors cursor-pointer"
            >
              Reprogramar turno
            </motion.button>
          )}

          {esCancelable && (
            <AnimatePresence mode="wait">
              {!confirmingCancel ? (
                <motion.button
                  key="btn-open-cancel"
                  type="button"
                  whileTap={{ scale: 0.98 }}
                  onClick={() => setConfirmingCancel(true)}
                  className="w-full rounded-xl bg-bg-elevated hover:bg-red-950/40 border border-red-500/40 text-red-300 font-semibold text-sm py-3 px-4 transition-colors cursor-pointer"
                >
                  Cancelar Turno
                </motion.button>
              ) : (
                <motion.div
                  key="box-confirm-cancel"
                  initial={{ opacity: 0, y: 6 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0 }}
                  className="bg-red-950/30 border border-red-500/40 rounded-xl p-4 space-y-3"
                >
                  <p className="text-xs text-red-200 text-center font-medium">
                    {pierdeSena
                      ? `¿Confirmas cancelar y perder tu seña de $${formatMonto(turno.montoSena)}?`
                      : '¿Confirmas que deseas liberar este horario?'}
                  </p>
                  <div className="flex gap-2">
                    <button
                      type="button"
                      disabled={canceling}
                      onClick={handleConfirmCancel}
                      className="flex-1 rounded-lg bg-red-600 hover:bg-red-500 disabled:opacity-50 text-white font-bold text-xs py-2.5 px-3 transition-colors cursor-pointer"
                    >
                      {canceling ? 'Cancelando...' : 'Sí, cancelar turno'}
                    </button>
                    <button
                      type="button"
                      disabled={canceling}
                      onClick={() => setConfirmingCancel(false)}
                      className="flex-1 rounded-lg bg-bg-elevated border border-border-subtle text-text-primary text-xs py-2.5 px-3 hover:border-gold-primary transition-colors cursor-pointer"
                    >
                      Mantener cita
                    </button>
                  </div>
                </motion.div>
              )}
            </AnimatePresence>
          )}
        </div>

        {turno.comercioSlug && (
          <div className="pt-2 text-center border-t border-border-subtle">
            <Link
              to={`/r/${turno.comercioSlug}`}
              className="text-xs text-gold-primary hover:text-gold-hover font-medium underline-offset-4 hover:underline"
            >
              Reservar un nuevo turno en {turno.comercioNombre}
            </Link>
          </div>
        )}
      </motion.div>

      <RescheduleModal
        isOpen={rescheduleOpen}
        onClose={() => setRescheduleOpen(false)}
        turno={turno}
        token={token}
        onSuccess={handleRescheduleSuccess}
      />
    </div>
  );
}