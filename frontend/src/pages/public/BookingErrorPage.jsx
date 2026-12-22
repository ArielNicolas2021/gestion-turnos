import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router';
import { motion } from 'motion/react';
import { publicTurnoService } from '../../services/publicTurnoService';

const formatRemaining = (ms) => {
  if (ms <= 0) return '00:00';
  const totalSeconds = Math.floor(ms / 1000);
  const mins = String(Math.floor(totalSeconds / 60)).padStart(2, '0');
  const secs = String(totalSeconds % 60).padStart(2, '0');
  return `${mins}:${secs}`;
};

export default function BookingErrorPage() {
  const [searchParams] = useSearchParams();
  const token =
    searchParams.get('token') || searchParams.get('external_reference') || '';
  const queryInitPoint = searchParams.get('init_point') || '';
  const queryExpiraEn = searchParams.get('expiraEn') || '';

  const [turno, setTurno] = useState(null);
  const [remainingMs, setRemainingMs] = useState(null);
  const [retrying, setRetrying] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!token) return;
    publicTurnoService
      .getDetalle(token)
      .then((data) => setTurno(data))
      .catch(() => { });
  }, [token]);

  useEffect(() => {
    const expiraIso = queryExpiraEn || turno?.expiraEn;
    if (!expiraIso) return;

    const target = new Date(expiraIso).getTime();
    const tick = () => setRemainingMs(Math.max(0, target - Date.now()));
    tick();

    const interval = setInterval(tick, 1000);
    return () => clearInterval(interval);
  }, [queryExpiraEn, turno?.expiraEn]);

  const expirado =
    turno?.estadoTurno === 'EXPIRADO' ||
    (remainingMs !== null && remainingMs <= 0);

  const handleRetryPayment = async () => {
    setError('');
    if (queryInitPoint && !expirado) {
      window.location.assign(queryInitPoint);
      return;
    }

    if (!token) return;
    setRetrying(true);
    try {
      const res = await publicTurnoService.reintentarPago(token);
      const url = res.initPoint || res.init_point;
      if (!url) throw new Error('No se pudo obtener el enlace de pago.');
      window.location.assign(url);
    } catch (err) {
      setError(err.message);
    } finally {
      setRetrying(false);
    }
  };

  return (
    <main className="min-h-screen bg-bg-base text-text-primary flex items-center justify-center px-4 py-10">
      <motion.div
        initial={{ opacity: 0, scale: 0.96, y: 10 }}
        animate={{ opacity: 1, scale: 1, y: 0 }}
        transition={{ duration: 0.3, ease: [0.22, 1, 0.36, 1] }}
        className="w-full max-w-md bg-bg-surface border border-red-500/40 rounded-2xl p-6 sm:p-8 text-center shadow-2xl space-y-5"
      >
        <div className="w-14 h-14 mx-auto rounded-full bg-red-950/60 border border-red-500/50 text-red-300 flex items-center justify-center">
          <svg className="w-7 h-7" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2.4}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M6 18L18 6M6 6l12 12" />
          </svg>
        </div>

        <div className="space-y-1.5">
          <span className="inline-block text-[11px] font-semibold uppercase tracking-[0.2em] text-red-300">
            {expirado ? 'Reserva Expirada' : 'Pago No Completado'}
          </span>
          <h1 className="font-serif text-3xl font-semibold text-text-primary">
            {expirado ? 'Se venció el plazo de pago' : 'No pudimos acreditar tu seña'}
          </h1>
          <p className="text-xs text-text-secondary leading-relaxed">
            {expirado
              ? 'Pasaron más de 15 minutos sin acreditarse el pago y el horario fue liberado automáticamente.'
              : 'Tu horario sigue bloqueado temporalmente durante 15 minutos para que puedas reintentar el pago sin perderlo.'}
          </p>
        </div>

        {!expirado && remainingMs !== null && (
          <div className="rounded-xl bg-amber-950/40 border border-gold-primary/40 px-4 py-3">
            <span className="block text-[10px] uppercase tracking-wider text-text-secondary">
              Tiempo restante para completar el pago
            </span>
            <p className="text-2xl font-bold text-gold-primary tabular-nums mt-0.5">
              {formatRemaining(remainingMs)}
            </p>
          </div>
        )}

        {error && (
          <div role="alert" className="rounded-xl bg-red-950/50 border border-red-500/40 px-3.5 py-2.5 text-xs text-red-200">
            {error}
          </div>
        )}

        <div className="space-y-2.5 pt-1">
          {!expirado && (token || queryInitPoint) && (
            <motion.button
              type="button"
              whileTap={{ scale: 0.98 }}
              disabled={retrying}
              onClick={handleRetryPayment}
              className="w-full rounded-xl bg-gold-primary hover:bg-gold-hover disabled:opacity-50 text-bg-base font-bold text-sm py-3.5 px-4 transition-colors cursor-pointer"
            >
              {retrying ? 'Generando enlace...' : 'Reintentar pago en Mercado Pago'}
            </motion.button>
          )}

          {token && (
            <Link
              to={`/turno/${token}`}
              className="block w-full rounded-xl bg-bg-elevated border border-border-subtle hover:border-gold-primary text-xs font-medium text-text-primary py-3 px-4 transition-colors"
            >
              Ver estado de mi turno
            </Link>
          )}

          {expirado && turno?.comercioSlug && (
            <Link
              to={`/r/${turno.comercioSlug}`}
              className="block w-full rounded-xl bg-gold-primary hover:bg-gold-hover text-bg-base font-bold text-sm py-3.5 px-4 transition-colors"
            >
              Elegir un nuevo horario
            </Link>
          )}
        </div>
      </motion.div>
    </main>
  );
}