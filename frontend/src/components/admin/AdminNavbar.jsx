import { useState } from 'react';
import { motion, AnimatePresence } from 'motion/react';
import { useAuth } from '../../context/AuthContext';

export function AdminNavbar({ onOpenMobileMenu, isMobileMenuOpen }) {
  const { user, logout } = useAuth();
  const [copied, setCopied] = useState(false);

  const publicUrl = `${window.location.origin}/r/${user?.slugUrl || ''}`;

  const handleCopyLink = async () => {
    try {
      await navigator.clipboard.writeText(publicUrl);
      setCopied(true);
      setTimeout(() => setCopied(false), 2500);
    } catch {
      prompt('Copia tu enlace público:', publicUrl);
    }
  };

  return (
    <header className="h-16 bg-bg-surface border-b border-border-subtle sticky top-0 z-30 px-4 lg:px-8 flex items-center justify-between gap-4">
      <div className="flex items-center gap-3 min-w-0">
        <button
          type="button"
          onClick={onOpenMobileMenu}
          aria-label="Abrir menú de navegación"
          aria-expanded={isMobileMenuOpen}
          className="lg:hidden p-2 rounded-lg bg-bg-elevated border border-border-subtle text-text-primary hover:border-gold-primary transition-colors cursor-pointer"
        >
          <svg className="w-5 h-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M4 6h16M4 12h16M4 18h16" />
          </svg>
        </button>

        <div className="truncate">
          <span className="block text-[10px] uppercase tracking-[0.2em] text-gold-primary font-semibold">
            Panel de Gestión
          </span>
          <h1 className="font-serif text-xl sm:text-2xl font-semibold text-text-primary truncate leading-tight">
            {user?.nombreComercial || 'Mi Comercio'}
          </h1>
        </div>
      </div>

      <div className="flex items-center gap-2.5 shrink-0">
        <motion.button
          type="button"
          whileTap={{ scale: 0.96 }}
          onClick={handleCopyLink}
          title={publicUrl}
          className={`flex items-center gap-2 px-3.5 py-2 rounded-lg border text-xs font-semibold transition-colors cursor-pointer ${copied
              ? 'bg-emerald-950/60 border-emerald-500/50 text-emerald-300'
              : 'bg-bg-elevated border-gold-primary/60 hover:border-gold-primary text-gold-primary'
            }`}
        >
          <AnimatePresence mode="wait" initial={false}>
            {copied ? (
              <motion.span
                key="copied"
                initial={{ opacity: 0, y: -4 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: 4 }}
                transition={{ duration: 0.15 }}
                className="flex items-center gap-1.5"
              >
                <svg className="w-4 h-4 shrink-0" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                  <path strokeLinecap="round" strokeLinejoin="round" d="M5 13l4 4L19 7" />
                </svg>
                <span className="hidden sm:inline">Link copiado</span>
                <span className="sm:hidden">Copiado</span>
              </motion.span>
            ) : (
              <motion.span
                key="copy"
                initial={{ opacity: 0, y: -4 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: 4 }}
                transition={{ duration: 0.15 }}
                className="flex items-center gap-1.5"
              >
                <svg className="w-4 h-4 shrink-0" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    d="M8 16H6a2 2 0 01-2-2V6a2 2 0 012-2h8a2 2 0 012 2v2m-6 12h8a2 2 0 002-2v-8a2 2 0 00-2-2h-8a2 2 0 00-2 2v8a2 2 0 002 2z"
                  />
                </svg>
                <span className="hidden sm:inline">Copiar link público</span>
                <span className="sm:hidden">Link</span>
              </motion.span>
            )}
          </AnimatePresence>
        </motion.button>

        <motion.button
          type="button"
          whileTap={{ scale: 0.96 }}
          onClick={logout}
          title="Cerrar sesión"
          className="flex items-center gap-1.5 px-3 py-2 rounded-lg bg-bg-elevated border border-border-subtle hover:border-red-400/50 text-xs text-text-secondary hover:text-red-300 transition-colors cursor-pointer"
        >
          <svg className="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
            <path
              strokeLinecap="round"
              strokeLinejoin="round"
              d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1"
            />
          </svg>
          <span className="hidden md:inline">Salir</span>
        </motion.button>
      </div>
    </header>
  );
}