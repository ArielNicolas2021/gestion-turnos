import { useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'motion/react';
import { publicBookingService } from '../../services/publicBookingService';
import { publicTurnoService } from '../../services/publicTurnoService';

const getTodayIsoLocal = () => {
  const now = new Date();
  const offset = now.getTimezoneOffset() * 60000;
  return new Date(now.getTime() - offset).toISOString().split('T')[0];
};

const shortTime = (t) => (t ? t.slice(0, 5) : '');

export function RescheduleModal({ isOpen, onClose, turno, token, onSuccess }) {
  const [fecha, setFecha] = useState(getTodayIsoLocal);
  const [disponibilidad, setDisponibilidad] = useState(null);
  const [selectedProfesionalId, setSelectedProfesionalId] = useState(null);
  const [selectedSlot, setSelectedSlot] = useState(null);

  const [loadingSlots, setLoadingSlots] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!isOpen || !turno?.comercioSlug || !turno?.servicioId) return;

    setLoadingSlots(true);
    setError('');
    setSelectedSlot(null);

    publicBookingService
      .getDisponibilidad(turno.comercioSlug, {
        servicioId: turno.servicioId,
        fecha,
        profesionalId: selectedProfesionalId,
      })
      .then((data) => {
        setDisponibilidad(data);
        const profs = data?.profesionalesDisponibles || [];
        if (selectedProfesionalId === null && profs.length === 1) {
          setSelectedProfesionalId(profs[0].id);
        }
      })
      .catch((err) => {
        setError(err.message);
        setDisponibilidad(null);
      })
      .finally(() => setLoadingSlots(false));
  }, [isOpen, turno?.comercioSlug, turno?.servicioId, fecha, selectedProfesionalId]);

  const handleConfirm = async () => {
    if (!selectedSlot) return;
    setSubmitting(true);
    setError('');

    try {
      const updated = await publicTurnoService.reprogramar(token, {
        fecha,
        horaInicio: selectedSlot.horaInicio,
        profesionalId: selectedProfesionalId,
      });
      onSuccess(updated);
      onClose();
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const profesionales = disponibilidad?.profesionalesDisponibles || [];
  const slots = disponibilidad?.slotsDisponibles || [];

  return (
    <AnimatePresence>
      {isOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={() => !submitting && onClose()}
            className="fixed inset-0 bg-black/75 backdrop-blur-xs"
          />

          <motion.div
            initial={{ opacity: 0, scale: 0.96, y: 12 }}
            animate={{ opacity: 1, scale: 1, y: 0 }}
            exit={{ opacity: 0, scale: 0.96 }}
            role="dialog"
            aria-modal="true"
            aria-labelledby="reschedule-title"
            className="relative z-10 w-full max-w-md max-h-[90vh] overflow-y-auto bg-bg-surface border border-border-subtle rounded-2xl p-6 shadow-2xl space-y-4"
          >
            <div className="flex items-start justify-between gap-3 border-b border-border-subtle pb-3">
              <div>
                <span className="text-[10px] uppercase tracking-[0.2em] text-gold-primary font-semibold">
                  Reprogramación única
                </span>
                <h2 id="reschedule-title" className="font-serif text-2xl font-semibold text-text-primary">
                  Elegí nuevo día y hora
                </h2>
                <p className="text-[11px] text-text-secondary mt-0.5">
                  Tu seña abonada se traslada automáticamente al nuevo horario.
                </p>
              </div>
              <button
                type="button"
                onClick={onClose}
                aria-label="Cerrar modal"
                className="text-text-secondary hover:text-text-primary text-sm px-2 py-1 cursor-pointer"
              >
                ✕
              </button>
            </div>

            {error && (
              <div role="alert" className="rounded-xl bg-red-950/50 border border-red-500/40 px-3.5 py-2.5 text-xs text-red-200">
                {error}
              </div>
            )}

            {/* Fecha */}
            <div>
              <label htmlFor="rescheduleFecha" className="block text-[11px] uppercase tracking-wider text-text-secondary mb-1.5">
                Nueva fecha
              </label>
              <input
                id="rescheduleFecha"
                type="date"
                min={getTodayIsoLocal()}
                value={fecha}
                onChange={(e) => {
                  setSelectedProfesionalId(null);
                  setFecha(e.target.value);
                }}
                className="w-full rounded-xl bg-bg-elevated border border-border-subtle px-3.5 py-2.5 text-sm text-text-primary focus:outline-none focus:border-gold-primary"
              />
            </div>

            {/* Profesional (si hay 2 o más) */}
            {profesionales.length > 1 && (
              <div className="space-y-1.5">
                <span className="block text-[11px] uppercase tracking-wider text-text-secondary">
                  Profesional
                </span>
                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    onClick={() => setSelectedProfesionalId(null)}
                    className={`px-3 py-1.5 rounded-lg border text-xs font-medium cursor-pointer ${selectedProfesionalId === null
                        ? 'bg-bg-elevated border-gold-primary text-gold-primary'
                        : 'bg-bg-base border-border-subtle text-text-secondary'
                      }`}
                  >
                    Cualquiera
                  </button>
                  {profesionales.map((prof) => (
                    <button
                      key={prof.id}
                      type="button"
                      onClick={() => setSelectedProfesionalId(prof.id)}
                      className={`px-3 py-1.5 rounded-lg border text-xs font-medium cursor-pointer ${selectedProfesionalId === prof.id
                          ? 'bg-bg-elevated border-gold-primary text-text-primary'
                          : 'bg-bg-base border-border-subtle text-text-secondary'
                        }`}
                    >
                      {prof.nombre}
                    </button>
                  ))}
                </div>
              </div>
            )}

            {/* Slots */}
            <div className="space-y-2">
              <span className="block text-[11px] uppercase tracking-wider text-text-secondary">
                Horarios disponibles (24 hs)
              </span>

              {loadingSlots ? (
                <p className="text-xs text-text-secondary">Buscando horarios libres...</p>
              ) : slots.length === 0 ? (
                <p className="text-xs text-text-secondary">
                  No hay horarios disponibles para esta fecha.
                </p>
              ) : (
                <div className="grid grid-cols-3 sm:grid-cols-4 gap-2">
                  {slots.map((slot) => {
                    const active = selectedSlot?.horaInicio === slot.horaInicio;
                    return (
                      <button
                        key={slot.horaInicio}
                        type="button"
                        onClick={() => setSelectedSlot(slot)}
                        className={`py-2 px-2 rounded-xl border text-xs font-semibold tabular-nums transition-colors cursor-pointer ${active
                            ? 'bg-gold-primary border-gold-primary text-bg-base font-bold'
                            : 'bg-bg-elevated border-border-subtle text-text-primary hover:border-gold-primary/60'
                          }`}
                      >
                        {shortTime(slot.horaInicio)} hs
                      </button>
                    );
                  })}
                </div>
              )}
            </div>

            <div className="flex gap-2 pt-2 border-t border-border-subtle">
              <button
                type="button"
                onClick={onClose}
                disabled={submitting}
                className="flex-1 py-2.5 rounded-xl bg-bg-elevated border border-border-subtle text-xs text-text-secondary hover:text-text-primary cursor-pointer"
              >
                Cancelar
              </button>
              <motion.button
                type="button"
                whileTap={{ scale: 0.98 }}
                disabled={!selectedSlot || submitting}
                onClick={handleConfirm}
                className="flex-1 py-2.5 rounded-xl bg-gold-primary hover:bg-gold-hover disabled:opacity-50 text-bg-base font-bold text-xs cursor-pointer"
              >
                {submitting ? 'Reprogramando...' : 'Confirmar cambio'}
              </motion.button>
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  );
}