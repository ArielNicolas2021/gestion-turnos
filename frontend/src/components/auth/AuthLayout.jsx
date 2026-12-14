import { motion } from 'motion/react';

export function AuthLayout({ title, subtitle, children }) {
  return (
    <main className="min-h-screen bg-bg-base flex items-center justify-center px-4 py-10">
      <motion.div
        initial={{ opacity: 0, y: 14 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.35, ease: [0.22, 1, 0.36, 1] }}
        className="w-full max-w-md bg-bg-surface border border-border-subtle rounded-2xl p-6 sm:p-8 shadow-2xl"
      >
        <div className="text-center mb-7">
          <span className="inline-block text-xs font-semibold tracking-[0.2em] uppercase text-gold-primary mb-2">
            Gestión de Turnos & Señas
          </span>
          <h1 className="font-serif text-3xl sm:text-4xl font-semibold text-text-primary">
            {title}
          </h1>
          {subtitle && (
            <p className="text-sm text-text-secondary mt-2">{subtitle}</p>
          )}
        </div>

        {children}
      </motion.div>
    </main>
  );
}