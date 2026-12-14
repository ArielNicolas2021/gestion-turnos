import { useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'motion/react';
import { servicioService } from '../../services/servicioService';
import { FormField } from '../../components/ui/FormField';

const INITIAL_FORM = {
  nombre: '',
  descripcionBreve: '',
  duracionMinutos: '30',
  precioTotal: '',
  montoSena: '0',
};

export default function ServicesManagerPage() {
  const [servicios, setServicios] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [editingId, setEditingId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const loadServicios = async () => {
    try {
      const data = await servicioService.getAll();
      setServicios(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadServicios();
  }, []);

  const handleChange = (e) => {
    setForm((prev) => ({ ...prev, [e.target.name]: e.target.value }));
  };

  const handleEdit = (servicio) => {
    setEditingId(servicio.id);
    setForm({
      nombre: servicio.nombre,
      descripcionBreve: servicio.descripcionBreve || '',
      duracionMinutos: String(servicio.duracionMinutos),
      precioTotal: String(servicio.precioTotal),
      montoSena: String(servicio.montoSena),
    });
    setError('');
  };

  const handleCancelEdit = () => {
    setEditingId(null);
    setForm(INITIAL_FORM);
    setError('');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSaving(true);

    const payload = {
      nombre: form.nombre.trim(),
      descripcionBreve: form.descripcionBreve.trim() || null,
      duracionMinutos: Number(form.duracionMinutos),
      precioTotal: Number(form.precioTotal),
      montoSena: Number(form.montoSena || 0),
    };

    try {
      if (editingId) {
        await servicioService.update(editingId, payload);
      } else {
        await servicioService.create(payload);
      }
      handleCancelEdit();
      await loadServicios();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  };

  const handleToggleActivo = async (servicio) => {
    try {
      await servicioService.toggleActivo(servicio.id, servicio.activo);
      await loadServicios();
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
      <section className="lg:col-span-5 bg-bg-surface border border-border-subtle rounded-xl p-5 h-fit">
        <h2 className="font-serif text-2xl font-semibold text-text-primary mb-1">
          {editingId ? 'Editar Servicio' : 'Nuevo Servicio'}
        </h2>
        <p className="text-xs text-text-secondary mb-4">
          Define duración, valor final y seña requerida para reservar.
        </p>

        {error && (
          <div role="alert" className="mb-4 rounded-lg bg-red-950/50 border border-red-500/40 px-3.5 py-2.5 text-xs text-red-200">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-3.5">
          <FormField
            id="nombre"
            label="Nombre del servicio"
            placeholder="Ej. Corte + Barba Premium"
            maxLength={120}
            value={form.nombre}
            onChange={handleChange}
          />

          <FormField
            id="descripcionBreve"
            label="Descripción breve (opcional)"
            placeholder="Incluye lavado y terminación"
            maxLength={300}
            required={false}
            value={form.descripcionBreve}
            onChange={handleChange}
          />

          <div className="grid grid-cols-3 gap-2.5">
            <FormField
              id="duracionMinutos"
              label="Duración (min)"
              type="number"
              value={form.duracionMinutos}
              onChange={handleChange}
            />
            <FormField
              id="precioTotal"
              label="Precio ($)"
              type="number"
              value={form.precioTotal}
              onChange={handleChange}
            />
            <FormField
              id="montoSena"
              label="Seña ($)"
              type="number"
              value={form.montoSena}
              onChange={handleChange}
            />
          </div>

          <div className="flex gap-2 pt-2">
            <motion.button
              type="submit"
              whileTap={{ scale: 0.98 }}
              disabled={saving}
              className="flex-1 rounded-lg bg-gold-primary hover:bg-gold-hover disabled:opacity-50 text-bg-base font-bold text-sm py-2.5 px-4 transition-colors cursor-pointer"
            >
              {saving ? 'Guardando...' : editingId ? 'Actualizar' : 'Agregar Servicio'}
            </motion.button>
            {editingId && (
              <button
                type="button"
                onClick={handleCancelEdit}
                className="px-4 py-2.5 rounded-lg bg-bg-elevated border border-border-subtle text-xs text-text-secondary hover:text-text-primary cursor-pointer"
              >
                Cancelar
              </button>
            )}
          </div>
        </form>
      </section>

      <section className="lg:col-span-7 space-y-3">
        <h2 className="font-serif text-2xl font-semibold text-text-primary">
          Catálogo Activo ({servicios.length})
        </h2>

        {loading ? (
          <p className="text-sm text-text-secondary">Cargando servicios...</p>
        ) : servicios.length === 0 ? (
          <div className="bg-bg-surface border border-border-subtle rounded-xl p-6 text-center text-sm text-text-secondary">
            Aún no cargaste servicios. Crea el primero desde el formulario.
          </div>
        ) : (
          <AnimatePresence initial={false}>
            {servicios.map((s) => (
              <motion.div
                key={s.id}
                layout
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: s.activo ? 1 : 0.6, y: 0 }}
                exit={{ opacity: 0, scale: 0.96 }}
                transition={{ duration: 0.2 }}
                className={`bg-bg-surface border rounded-xl p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4 ${s.activo ? 'border-border-subtle' : 'border-border-subtle/50'
                  }`}
              >
                <div>
                  <div className="flex items-center gap-2">
                    <h3 className="font-semibold text-text-primary">{s.nombre}</h3>
                    {!s.activo && (
                      <span className="text-[10px] uppercase tracking-wider px-2 py-0.5 rounded bg-bg-elevated text-text-secondary">
                        Inactivo
                      </span>
                    )}
                  </div>
                  {s.descripcionBreve && (
                    <p className="text-xs text-text-secondary mt-0.5">{s.descripcionBreve}</p>
                  )}
                  <div className="flex flex-wrap gap-3 mt-2 text-xs">
                    <span className="text-text-secondary">{s.duracionMinutos} min</span>
                    <span className="text-text-primary font-medium">Total: ${s.precioTotal}</span>
                    <span className="text-gold-primary font-medium">Seña: ${s.montoSena}</span>
                  </div>
                </div>

                <div className="flex items-center gap-2 shrink-0">
                  <button
                    type="button"
                    onClick={() => handleEdit(s)}
                    className="px-3 py-1.5 rounded-lg bg-bg-elevated border border-border-subtle hover:border-gold-primary text-xs text-text-primary transition-colors cursor-pointer"
                  >
                    Editar
                  </button>
                  <button
                    type="button"
                    onClick={() => handleToggleActivo(s)}
                    className="px-3 py-1.5 rounded-lg bg-bg-elevated border border-border-subtle hover:border-border-subtle/80 text-xs text-text-secondary hover:text-text-primary transition-colors cursor-pointer"
                  >
                    {s.activo ? 'Desactivar' : 'Activar'}
                  </button>
                </div>
              </motion.div>
            ))}
          </AnimatePresence>
        )}
      </section>
    </div>
  );
}