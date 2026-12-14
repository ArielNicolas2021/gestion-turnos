import { useEffect, useState } from 'react';
import { profesionalService } from '../../services/profesionalService';
import { FormField } from '../../components/ui/FormField';
import { WeeklyScheduleEditor } from '../../components/admin/WeeklyScheduleEditor';

export default function StaffManagerPage() {
  const [profesionales, setProfesionales] = useState([]);
  const [selectedProf, setSelectedProf] = useState(null);
  const [form, setForm] = useState({ nombre: '', especialidad: '' });
  const [editingId, setEditingId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const loadProfesionales = async () => {
    try {
      const data = await profesionalService.getAll();
      setProfesionales(data);
      if (data.length > 0 && !selectedProf) {
        setSelectedProf(data[0]);
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadProfesionales();
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSaving(true);

    const payload = {
      nombre: form.nombre.trim(),
      especialidad: form.especialidad.trim() || null,
    };

    try {
      if (editingId) {
        await profesionalService.update(editingId, payload);
      } else {
        const created = await profesionalService.create(payload);
        setSelectedProf(created);
      }
      setForm({ nombre: '', especialidad: '' });
      setEditingId(null);
      await loadProfesionales();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  };

  const handleEdit = (prof, e) => {
    e.stopPropagation();
    setEditingId(prof.id);
    setForm({ nombre: prof.nombre, especialidad: prof.especialidad || '' });
  };

  const handleDesactivar = async (prof, e) => {
    e.stopPropagation();
    try {
      await profesionalService.desactivar(prof.id);
      if (selectedProf?.id === prof.id) setSelectedProf(null);
      await loadProfesionales();
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
      {/* Columna izquierda: Alta y Lista de Profesionales */}
      <div className="lg:col-span-5 space-y-5">
        <section className="bg-bg-surface border border-border-subtle rounded-xl p-5">
          <h2 className="font-serif text-2xl font-semibold text-text-primary mb-3">
            {editingId ? 'Editar Profesional' : 'Nuevo Profesional'}
          </h2>

          {error && (
            <div role="alert" className="mb-3 rounded-lg bg-red-950/50 border border-red-500/40 px-3.5 py-2.5 text-xs text-red-200">
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-3">
            <FormField
              id="nombre"
              label="Nombre completo"
              placeholder="Ej. Lucas Martínez"
              maxLength={100}
              value={form.nombre}
              onChange={(e) => setForm((p) => ({ ...p, nombre: e.target.value }))}
            />
            <FormField
              id="especialidad"
              label="Especialidad / Rol (opcional)"
              placeholder="Ej. Barbero Senior"
              maxLength={100}
              required={false}
              value={form.especialidad}
              onChange={(e) => setForm((p) => ({ ...p, especialidad: e.target.value }))}
            />

            <div className="flex gap-2 pt-1">
              <button
                type="submit"
                disabled={saving}
                className="flex-1 rounded-lg bg-gold-primary hover:bg-gold-hover disabled:opacity-50 text-bg-base font-bold text-sm py-2.5 px-4 transition-colors cursor-pointer"
              >
                {saving ? 'Guardando...' : editingId ? 'Actualizar' : 'Agregar Profesional'}
              </button>
              {editingId && (
                <button
                  type="button"
                  onClick={() => {
                    setEditingId(null);
                    setForm({ nombre: '', especialidad: '' });
                  }}
                  className="px-3 py-2.5 rounded-lg bg-bg-elevated border border-border-subtle text-xs text-text-secondary cursor-pointer"
                >
                  Cancelar
                </button>
              )}
            </div>
          </form>
        </section>

        {/* Lista de Profesionales */}
        <section className="space-y-2.5">
          <h3 className="text-xs uppercase tracking-wider text-text-secondary font-semibold">
            Equipo (selecciona uno para editar sus horarios)
          </h3>

          {loading ? (
            <p className="text-sm text-text-secondary">Cargando equipo...</p>
          ) : profesionales.length === 0 ? (
            <p className="text-sm text-text-secondary bg-bg-surface border border-border-subtle rounded-xl p-4">
              Aún no hay profesionales cargados.
            </p>
          ) : (
            profesionales.map((prof) => {
              const isSelected = selectedProf?.id === prof.id;
              return (
                <div
                  key={prof.id}
                  onClick={() => setSelectedProf(prof)}
                  className={`p-3.5 rounded-xl border transition-colors cursor-pointer flex items-center justify-between gap-3 ${isSelected
                      ? 'bg-bg-elevated border-gold-primary'
                      : 'bg-bg-surface border-border-subtle hover:border-border-subtle/80'
                    } ${!prof.activo ? 'opacity-55' : ''}`}
                >
                  <div>
                    <p className="font-medium text-sm text-text-primary">{prof.nombre}</p>
                    <p className="text-xs text-text-secondary">
                      {prof.especialidad || 'Profesional'} {!prof.activo && '· Inactivo'}
                    </p>
                  </div>

                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={(e) => handleEdit(prof, e)}
                      className="text-xs text-text-secondary hover:text-gold-primary px-2 py-1 cursor-pointer"
                    >
                      Editar
                    </button>
                    {prof.activo && (
                      <button
                        type="button"
                        onClick={(e) => handleDesactivar(prof, e)}
                        className="text-xs text-text-secondary hover:text-red-400 px-2 py-1 cursor-pointer"
                      >
                        Baja
                      </button>
                    )}
                  </div>
                </div>
              );
            })
          )}
        </section>
      </div>

      {/* Columna derecha: Editor de Horarios del profesional seleccionado */}
      <div className="lg:col-span-7">
        {selectedProf ? (
          <WeeklyScheduleEditor profesional={selectedProf} />
        ) : (
          <div className="bg-bg-surface border border-border-subtle rounded-xl p-8 text-center text-sm text-text-secondary">
            Crea o selecciona un profesional para configurar sus horarios semanales.
          </div>
        )}
      </div>
    </div>
  );
}