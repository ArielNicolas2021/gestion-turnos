import { Link, useSearchParams } from 'react-router';
import { motion } from 'motion/react';

export default function BookingSuccessPage() {
  const [searchParams] = useSearchParams();
  const token =
    searchParams.get('token') || searchParams.get('external_reference') || '';

  return (
    <main className="min-h-screen bg-bg-base text-text-primary flex items-center justify-center px-4 py-10">
      <motion.div
        initial={{ opacity: 0, scale: 0.96, y: 10 }}
        animate={{ opacity: 1, scale: 1, y: 0 }}
        transition={{ duration: 0.3, ease: [0.22, 1, 0.36, 1] }}
        className="w-full max-w-md bg-bg-surface border border-emerald-500/40 rounded-2xl p-6 sm:p-8 text-center shadow-2xl space-y-5"
      >
        <div className="w-14 h-14 mx-auto rounded-full bg-emerald-950/60 border border-emerald-500/50 text-emerald-300 flex items-center justify-center">
          <svg className="w-7 h-7" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2.4}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M5 13l4 4L19 7" />
          </svg>
        </div>

        <div className="space-y-1.5">
          <span className="inline-block text-[11px] font-semibold uppercase tracking-[0.2em] text-emerald-300">
            Pago Acreditado
          </span>
          <h1 className="font-serif text-3xl font-semibold text-text-primary">
            ¡Tu seña fue confirmada!
          </h1>
          <p className="text-xs text-text-secondary leading-relaxed">
            Tu turno quedó confirmado en la agenda del comercio. Desde tu enlace único podés revisar los datos, reprogramar o cancelar si lo necesitás.
          </p>
        </div>

        {token ? (
          <Link
            to={`/turno/${token}`}
            className="block w-full rounded-xl bg-gold-primary hover:bg-gold-hover text-bg-base font-bold text-sm py-3.5 px-4 transition-colors"
          >
            Ver mi turno
          </Link>
        ) : (
          <div className="rounded-xl bg-bg-elevated border border-border-subtle px-4 py-3 text-xs text-text-secondary">
            Revisá tu WhatsApp o email para acceder al enlace de tu turno.
          </div>
        )}
      </motion.div>
    </main>
  );
}