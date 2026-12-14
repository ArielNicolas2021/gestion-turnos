import { NavLink } from 'react-router';
import { motion, AnimatePresence } from 'motion/react';
import { useAuth } from '../../context/AuthContext';
import { ADMIN_NAV_ITEMS } from '../../config/adminNavigation';

function SidebarBody({ onClose, layoutScope }) {
  const { user } = useAuth();

  return (
    <div className="flex flex-col h-full bg-bg-surface border-r border-border-subtle w-64">
      <div className="h-16 px-5 border-b border-border-subtle flex items-center justify-between shrink-0">
        <div className="flex items-center gap-2.5">
          <span className="w-2.5 h-2.5 rounded-full bg-gold-primary" />
          <span className="font-serif text-lg font-semibold tracking-wide text-text-primary">
            Turnos & Señas
          </span>
        </div>

        <button
          type="button"
          onClick={onClose}
          aria-label="Cerrar menú"
          className="lg:hidden p-1.5 rounded-lg text-text-secondary hover:text-text-primary cursor-pointer"
        >
          <svg className="w-5 h-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M6 18L18 6M6 6l12 12" />
          </svg>
        </button>
      </div>

      <nav aria-label="Menú principal" className="flex-1 px-3 py-5 space-y-1.5 overflow-y-auto">
        <p className="px-3.5 pb-2 text-[10px] font-semibold uppercase tracking-[0.2em] text-text-secondary">
          Configuración
        </p>

        {ADMIN_NAV_ITEMS.map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            onClick={onClose}
            className="relative block rounded-xl px-3.5 py-3 transition-colors text-text-secondary hover:text-text-primary"
          >
            {({ isActive }) => (
              <>
                {isActive && (
                  <motion.span
                    layoutId={`activeNavIndicator-${layoutScope}`}
                    transition={{ type: 'spring', stiffness: 420, damping: 32 }}
                    className="absolute inset-0 rounded-xl bg-gold-primary/10 border border-gold-primary"
                  />
                )}
                <div className="relative z-10">
                  <div className="flex items-center justify-between">
                    <span className={`text-sm font-semibold ${isActive ? 'text-gold-primary' : ''}`}>
                      {item.label}
                    </span>
                    {isActive && <span className="w-1.5 h-1.5 rounded-full bg-gold-primary" />}
                  </div>
                  <p className="text-[11px] text-text-secondary mt-0.5">{item.description}</p>
                </div>
              </>
            )}
          </NavLink>
        ))}
      </nav>

      <div className="p-4 border-t border-border-subtle bg-bg-base/40">
        <div className="rounded-lg bg-bg-elevated border border-border-subtle p-3">
          <span className="block text-[10px] uppercase tracking-wider text-text-secondary">
            Tu URL de reservas
          </span>
          <p className="text-xs font-medium text-gold-primary truncate mt-0.5">
            /r/{user?.slugUrl}
          </p>
          <p className="text-[11px] text-text-secondary truncate mt-1">
            {user?.email}
          </p>
        </div>
      </div>
    </div>
  );
}

export function AdminSidebar({ isOpen, onClose }) {
  return (
    <>
      <aside className="hidden lg:block shrink-0">
        <SidebarBody onClose={onClose} layoutScope="desktop" />
      </aside>

      <AnimatePresence>
        {isOpen && (
          <div className="fixed inset-0 z-40 lg:hidden flex">
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              transition={{ duration: 0.2 }}
              onClick={onClose}
              aria-hidden="true"
              className="fixed inset-0 bg-black/70 backdrop-blur-xs"
            />
            <motion.aside
              initial={{ x: '-100%' }}
              animate={{ x: 0 }}
              exit={{ x: '-100%' }}
              transition={{ type: 'spring', stiffness: 380, damping: 34 }}
              className="relative z-50 h-full"
            >
              <SidebarBody onClose={onClose} layoutScope="mobile" />
            </motion.aside>
          </div>
        )}
      </AnimatePresence>
    </>
  );
}