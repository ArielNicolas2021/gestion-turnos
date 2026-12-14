import { useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'motion/react';
import { profesionalService } from '../../services/profesionalService';

const DIAS_SEMANA = [
  { value: 1, label: 'Lunes' },
  { value: 2, label: 'Martes' },
  { value: 3, label: 'Miércoles' },
  { value: 4, label: 'Jueves' },
  { value: 5, label: 'Viernes' },
  { value: 6, label: 'Sábado' },
  { value: 0, label: 'Domingo' },
];

const TIME_OPTIONS_24H = Array.from({ length: 24 * 4 }, (_, i) => {
  const hours = String(Math.floor(i / 4)).padStart(2, '0');
  const minutes = String((i % 4) * 15).padStart(2, '0');
  return `${hours}:${minutes}`;
});

const toShortTime = (timeStr) => (timeStr ? timeStr.slice(0, 5) : '09:00');
const toIsoTime = (timeStr) => (timeStr.length === 5 ? `${timeStr}:00` : timeStr);

function TimeSelect24({ value, onChange, ariaLabel }) {
  return (
    <select
      aria-label={ariaLabel}
      value={value}
      onChange={(e) => onChange(e.target.value)}
      className="rounded-md bg-bg-base border border-border-subtle px-2.5 py-1.5 text-xs font-medium text-text-primary tabular-nums focus:outline-none focus:border-gold-primary cursor-pointer"
    >
      {TIME_OPTIONS_24H.map((time) => (
        <option key={time} value={time}>
          {time} hs
        </option>
      ))}
    </select>
  );
}

export function WeeklyScheduleEditor({ profesional }) {
  const [franjas, setFranjas] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [feedback, setFeedback] = useState({ type: '', message: '' });

  useEffect(() => {
    if (!profesional) return;
    setLoading(true);
    setFeedback({ type: '', message: '' });

    profesionalService
      .getHorarios(profesional.id)
      .then((data) => {
        setFranjas(
          data.map((f) => ({
            uid: crypto.randomUUID(),
            diaSemana: f.diaSemana,
            horaInicio: toShortTime(f.horaInicio),
            horaFin: toShortTime(f.horaFin),
          }))
        );
      })
      .catch((err) => setFeedback({ type: 'error', message: err.message }))
      .finally(() => setLoading(false));
  }, [profesional]);

  const addFranja = (diaSemana) => {
    setFranjas((prev) => [
      ...prev,
      { uid: crypto.randomUUID(), diaSemana, horaInicio: '09:00', horaFin: '18:00' },
    ]);
  };

  const removeFranja = (uidToRemove) => {
    setFranjas((prev) => prev.filter((item) => item.uid !== uidToRemove));
  };

  const updateFranja = (uid, field, value) => {
    setFranjas((prev) =>
      prev.map((item) => (item.uid === uid ? { ...item, [field]: value } : item))
    );
  };

  const handleSave = async () => {
    setSaving(true);
    setFeedback({ type: '', message: '' });

    const payload = franjas.map((f) => ({
      diaSemana: f.diaSemana,
      horaInicio: toIsoTime(f.horaInicio),
      horaFin: toIsoTime(f.horaFin),
    }));

    try {
      await profesionalService.saveHorarios(profesional.id, payload);
      setFeedback({ type: 'success', message: 'Horarios guardados correctamente.' });
    } catch (err) {
      setFeedback({ type: 'error', message: err.message });
    } finally {
      setSaving(false);
    }
  };

  if (!profesional) return null;

  return (
    <motion.div
      key={profesional.id}
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.25 }}
      className="bg-bg-surface border border-border-subtle rounded-xl p-5"
    >
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 mb-4 pb-3 border-b border-border-subtle">
        <div>
          <h3 className="font-serif text-xl font-semibold text-text-primary">
            Horarios de {profesional.nombre}
          </h3>
          <p className="text-xs text-text-secondary">
            Formato 24 hs · Agrega una o más franjas por día (ej. mañana y tarde).
          </p>
        </div>

        <motion.button
          type="button"
          whileTap={{ scale: 0.96 }}
          onClick={handleSave}
          disabled={saving || loading}
          className="px-4 py-2 rounded-lg bg-gold-primary hover:bg-gold-hover disabled:opacity-50 text-bg-base font-bold text-xs transition-colors cursor-pointer shrink-0"
        >
          {saving ? 'Guardando...' : 'Guardar Grilla'}
        </motion.button>
      </div>

      <AnimatePresence>
        {feedback.message && (
          <motion.div
            initial={{ opacity: 0, height: 0 }}
            animate={{ opacity: 1, height: 'auto' }}
            exit={{ opacity: 0, height: 0 }}
            role="alert"
            className={`mb-4 rounded-lg px-3.5 py-2.5 text-xs border overflow-hidden ${feedback.type === 'error'
                ? 'bg-red-950/50 border-red-500/40 text-red-200'
                : 'bg-emerald-950/50 border-emerald-500/40 text-emerald-200'
              }`}
          >
            {feedback.message}
          </motion.div>
        )}
      </AnimatePresence>

      {loading ? (
        <p className="text-sm text-text-secondary">Cargando grilla horaria...</p>
      ) : (
        <div className="space-y-3">
          {DIAS_SEMANA.map((dia) => {
            const franjasDelDia = franjas.filter((f) => f.diaSemana === dia.value);

            return (
              <div
                key={dia.value}
                className="bg-bg-elevated/60 border border-border-subtle rounded-lg p-3 flex flex-col sm:flex-row sm:items-start justify-between gap-3"
              >
                <div className="w-28 pt-1">
                  <span className="text-sm font-medium text-text-primary">{dia.label}</span>
                  {franjasDelDia.length === 0 && (
                    <span className="block text-[11px] text-text-secondary">Cerrado</span>
                  )}
                </div>

                <div className="flex-1 space-y-2">
                  <AnimatePresence initial={false}>
                    {franjasDelDia.map((f) => (
                      <motion.div
                        key={f.uid}
                        initial={{ opacity: 0, y: -6 }}
                        animate={{ opacity: 1, y: 0 }}
                        exit={{ opacity: 0, x: -10 }}
                        transition={{ duration: 0.18 }}
                        className="flex items-center gap-2 flex-wrap"
                      >
                        <TimeSelect24
                          ariaLabel={`Hora inicio ${dia.label}`}
                          value={f.horaInicio}
                          onChange={(val) => updateFranja(f.uid, 'horaInicio', val)}
                        />
                        <span className="text-xs text-text-secondary">a</span>
                        <TimeSelect24
                          ariaLabel={`Hora fin ${dia.label}`}
                          value={f.horaFin}
                          onChange={(val) => updateFranja(f.uid, 'horaFin', val)}
                        />
                        <button
                          type="button"
                          onClick={() => removeFranja(f.uid)}
                          className="px-2 py-1 text-xs text-red-400 hover:text-red-300 cursor-pointer"
                          title="Eliminar franja"
                        >
                          Quitar
                        </button>
                      </motion.div>
                    ))}
                  </AnimatePresence>
                </div>

                <button
                  type="button"
                  onClick={() => addFranja(dia.value)}
                  className="text-xs text-gold-primary hover:text-gold-hover font-medium pt-1 shrink-0 cursor-pointer"
                >
                  + Agregar franja
                </button>
              </div>
            );
          })}
        </div>
      )}
    </motion.div>
  );
}