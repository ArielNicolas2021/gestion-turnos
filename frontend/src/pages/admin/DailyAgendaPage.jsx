import { useEffect, useState, useCallback } from 'react';
import { motion, AnimatePresence } from 'motion/react';
import { adminAgendaService } from '../../services/adminAgendaService';
import { profesionalService } from '../../services/profesionalService';
import { buildWhatsappResendUrl } from '../../utils/whatsapp';

const getTodayIsoLocal = () => {
  const now = new Date();
  const offset = now.getTimezoneOffset() * 60000;
  return new Date(now.getTime() - offset).toISOString().split('T')[0];
};

const ESTADO_BADGES = {
  CONFIRMADO: 'bg-emerald-950/60 border-emerald-500/40 text-emerald-300',
  PENDIENTE_PAGO: 'bg-amber-950/60 border-gold-primary/50 text-gold-primary',
  COMPLETADO: 'bg-sky-950/60 border-sky-500/40 text-sky-300',
  AUSENTE: 'bg-red-950/60 border-red-500/40 text-red-300',
  CANCELADO: 'bg-bg-elevated border-border-subtle text-text-secondary',
  EXPIRADO: 'bg-bg-elevated border-border-subtle text-text-secondary/60',
};

const shortTime = (t) => (t ? t.slice(0, 5) : '');

const formatMonto = (monto) =>
  Number(monto).toLocaleString('es-AR', {
    minimumFractionDigits: 0,
    maximumFractionDigits: 2,
  });

function DepositStatusBadge({ montoSena, estadoPago }) {
  const monto = Number(montoSena || 0);
  if (monto <= 0 || !estadoPago) return null;

  const config = {
    APROBADO: {
      label: `Seña Pagada $${formatMonto(monto)}`,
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
      label: `Saldo a Favor $${formatMonto(monto)}`,
      className: 'bg-sky-950/60 border-sky-500/40 text-sky-300',
    },
  };

  const badge = config[estadoPago];
  if (!badge) return null;

  return (
    <span
      className={`inline-flex items-center text-[10px] font-semibold px-2 py-0.5 rounded-full border ${badge.className}`}
    >
      {badge.label}
    </span>
  );
}

export default function DailyAgendaPage() {
  const [fecha, setFecha] = useState(getTodayIsoLocal);
  const [profesionales, setProfesionales] = useState([]);
  const [selectedProfId, setSelectedProfId] = useState('');

  const [agendaData, setAgendaData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [updatingId, setUpdatingId] = useState(null);
  const [error, setError] = useState('');

  // Detalle de turno seleccionado (GET /api/admin/agenda/turnos/{id})
  const [selectedTurnoDetalle, setSelectedTurnoDetalle] = useState(null);
  const [loadingDetalle, setLoadingDetalle] = useState(false);

  useEffect(() => {
    profesionalService
      .getAll()
      .then((data) => setProfesionales(Array.isArray(data) ? data : []))
      .catch(() => { });
  }, []);

  const loadAgenda = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminAgendaService.getAgendaDelDia({
        fecha,
        profesionalId: selectedProfId || null,
      });
      setAgendaData(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, [fecha, selectedProfId]);

  useEffect(() => {
    loadAgenda();
  }, [loadAgenda]);

  const handleOpenDetalle = async (turnoId) => {
    setLoadingDetalle(true);
    setError('');
    try {
      const detalle = await adminAgendaService.getDetalleTurno(turnoId);
      setSelectedTurnoDetalle(detalle);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoadingDetalle(false);
    }
  };

  const handleCompletar = async (turnoId, e) => {
    e?.stopPropagation();
    setUpdatingId(turnoId);
    setError('');
    try {
      await adminAgendaService.marcarCompletado(turnoId);
      if (selectedTurnoDetalle?.id === turnoId || selectedTurnoDetalle?.turnoId === turnoId) {
        setSelectedTurnoDetalle(null);
      }
      await loadAgenda();
    } catch (err) {
      setError(err.message);
    } finally {
      setUpdatingId(null);
    }
  };

  const handleAusente = async (turnoId, e) => {
    e?.stopPropagation();
    setUpdatingId(turnoId);
    setError('');
    try {
      await adminAgendaService.marcarAusente(turnoId);
      if (selectedTurnoDetalle?.id === turnoId || selectedTurnoDetalle?.turnoId === turnoId) {
        setSelectedTurnoDetalle(null);
      }
      await loadAgenda();
    } catch (err) {
      setError(err.message);
    } finally {
      setUpdatingId(null);
    }
  };

  const turnos = Array.isArray(agendaData?.turnos) ? agendaData.turnos : [];
  const metricas = agendaData?.metricas || agendaData || {};

  return (
    <div className="space-y-6">
      {/* Cabecera y Filtros */}
      <div className="bg-bg-surface border border-border-subtle rounded-xl p-5 flex flex-col md:flex-row md:items-end justify-between gap-4">
        <div>
          <h2 className="font-serif text-2xl font-semibold text-text-primary">
            Agenda Diaria
          </h2>
          <p className="text-xs text-text-secondary mt-0.5">
            Toca un turno para ver el detalle de pago o registra asistencia y ausencias.
          </p>
        </div>

        <div className="flex flex-col sm:flex-row gap-3">
          <div>
            <label htmlFor="agendaFecha" className="block text-[10px] uppercase tracking-wider text-text-secondary mb-1">
              Fecha
            </label>
            <div className="flex items-center gap-1.5">
              <input
                id="agendaFecha"
                type="date"
                value={fecha}
                onChange={(e) => setFecha(e.target.value)}
                className="rounded-lg bg-bg-elevated border border-border-subtle px-3 py-2 text-xs text-text-primary focus:outline-none focus:border-gold-primary"
              />
              {fecha !== getTodayIsoLocal() && (
                <button
                  type="button"
                  onClick={() => setFecha(getTodayIsoLocal())}
                  className="px-2.5 py-2 rounded-lg bg-bg-elevated border border-gold-primary/50 text-xs text-gold-primary hover:bg-gold-primary/10 transition-colors cursor-pointer"
                >
                  Hoy
                </button>
              )}
            </div>
          </div>

          <div>
            <label htmlFor="agendaProfesional" className="block text-[10px] uppercase tracking-wider text-text-secondary mb-1">
              Profesional
            </label>
            <select
              id="agendaProfesional"
              value={selectedProfId}
              onChange={(e) => setSelectedProfId(e.target.value)}
              className="w-full sm:w-48 rounded-lg bg-bg-elevated border border-border-subtle px-3 py-2 text-xs text-text-primary focus:outline-none focus:border-gold-primary cursor-pointer"
            >
              <option value="">Todos los profesionales</option>
              {profesionales.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.nombre}
                </option>
              ))}
            </select>
          </div>
        </div>
      </div>

      {/* Métricas del Día */}
      {!loading && agendaData && (
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
          <div className="bg-bg-surface border border-border-subtle rounded-xl p-3.5">
            <span className="text-[11px] text-text-secondary uppercase tracking-wider">Total Turnos</span>
            <p className="text-2xl font-bold text-text-primary mt-1 tabular-nums">
              {metricas.totalTurnos ?? turnos.length}
            </p>
          </div>

          <div className="bg-bg-surface border border-border-subtle rounded-xl p-3.5">
            <span className="text-[11px] text-text-secondary uppercase tracking-wider">Confirmados</span>
            <p className="text-2xl font-bold text-emerald-400 mt-1 tabular-nums">
              {metricas.confirmados ?? turnos.filter((t) => (t.estado || t.estadoTurno) === 'CONFIRMADO').length}
            </p>
          </div>

          <div className="bg-bg-surface border border-border-subtle rounded-xl p-3.5">
            <span className="text-[11px] text-text-secondary uppercase tracking-wider">Completados</span>
            <p className="text-2xl font-bold text-sky-400 mt-1 tabular-nums">
              {metricas.completados ?? turnos.filter((t) => (t.estado || t.estadoTurno) === 'COMPLETADO').length}
            </p>
          </div>

          <div className="bg-bg-surface border border-border-subtle rounded-xl p-3.5">
            <span className="text-[11px] text-text-secondary uppercase tracking-wider">Ausentes / Señas</span>
            <p className="text-2xl font-bold text-gold-primary mt-1 tabular-nums">
              {metricas.ausentes ?? turnos.filter((t) => (t.estado || t.estadoTurno) === 'AUSENTE').length}
            </p>
          </div>
        </div>
      )}

      {error && (
        <div role="alert" className="rounded-xl bg-red-950/50 border border-red-500/40 px-4 py-3 text-xs text-red-200">
          {error}
        </div>
      )}

      {/* Listado Cronológico de Turnos */}
      {loading ? (
        <p className="text-sm text-text-secondary">Cargando agenda del día...</p>
      ) : turnos.length === 0 ? (
        <div className="bg-bg-surface border border-border-subtle rounded-xl p-10 text-center">
          <p className="font-serif text-xl text-text-primary">Sin turnos para esta fecha</p>
          <p className="text-xs text-text-secondary mt-1">
            No hay reservas registradas con los filtros seleccionados.
          </p>
        </div>
      ) : (
        <div className="space-y-3">
          <AnimatePresence initial={false}>
            {turnos.map((turno) => {
              const id = turno.id ?? turno.turnoId;
              const estado = turno.estado || turno.estadoTurno;
              const esGestionable = estado === 'CONFIRMADO' || estado === 'PENDIENTE_PAGO';
              const isUpdating = updatingId === id;

              return (
                <motion.div
                  key={id}
                  layout
                  initial={{ opacity: 0, y: 8 }}
                  animate={{ opacity: 1, y: 0 }}
                  onClick={() => handleOpenDetalle(id)}
                  className="bg-bg-surface border border-border-subtle hover:border-gold-primary/50 rounded-xl p-4 flex flex-col lg:flex-row lg:items-center justify-between gap-4 transition-colors cursor-pointer"
                >
                  {/* Bloque Horario + Datos Principales */}
                  <div className="flex items-start sm:items-center gap-4">
                    <div className="bg-bg-elevated border border-border-subtle rounded-lg px-3 py-2 text-center shrink-0 min-w-[84px]">
                      <span className="block text-sm font-bold text-gold-primary tabular-nums">
                        {shortTime(turno.horaInicio)}
                      </span>
                      <span className="block text-[11px] text-text-secondary tabular-nums">
                        a {shortTime(turno.horaFin)} hs
                      </span>
                    </div>

                    <div className="min-w-0">
                      <div className="flex items-center gap-2 flex-wrap">
                        <h3 className="font-semibold text-text-primary text-sm">
                          {turno.clienteNombre || turno.nombreCliente}
                        </h3>
                        <span
                          className={`text-[10px] font-semibold uppercase tracking-wider px-2 py-0.5 rounded-full border ${ESTADO_BADGES[estado] || ESTADO_BADGES.CANCELADO
                            }`}
                        >
                          {estado?.replace('_', ' ')}
                        </span>
                        <DepositStatusBadge
                          montoSena={turno.montoSena}
                          estadoPago={turno.estadoPago}
                        />
                      </div>

                      <p className="text-xs text-text-secondary mt-1">
                        <span className="text-text-primary font-medium">{turno.servicioNombre}</span>
                        {' · '}
                        Barbero: <span className="text-gold-primary">{turno.profesionalNombre}</span>
                      </p>

                      {(turno.telefonoWhatsapp || turno.clienteTelefono) && (
                        <p className="text-[11px] text-text-secondary mt-0.5">
                          WhatsApp: {turno.telefonoWhatsapp || turno.clienteTelefono}
                        </p>
                      )}
                    </div>
                  </div>

                  {/* Acciones de Asistencia */}
                  {esGestionable && (
                    <div className="flex items-center gap-2 shrink-0 pt-2 lg:pt-0 border-t lg:border-t-0 border-border-subtle">
                      <motion.button
                        type="button"
                        whileTap={{ scale: 0.96 }}
                        disabled={isUpdating}
                        onClick={(e) => handleCompletar(id, e)}
                        className="flex-1 lg:flex-initial px-3.5 py-2 rounded-lg bg-emerald-950/60 hover:bg-emerald-900/70 border border-emerald-500/40 text-emerald-300 font-semibold text-xs transition-colors disabled:opacity-50 cursor-pointer"
                      >
                        ✓ Completado
                      </motion.button>

                      <motion.button
                        type="button"
                        whileTap={{ scale: 0.96 }}
                        disabled={isUpdating}
                        onClick={(e) => handleAusente(id, e)}
                        className="flex-1 lg:flex-initial px-3.5 py-2 rounded-lg bg-red-950/50 hover:bg-red-900/60 border border-red-500/40 text-red-300 font-semibold text-xs transition-colors disabled:opacity-50 cursor-pointer"
                      >
                        ✕ Ausente
                      </motion.button>
                    </div>
                  )}
                </motion.div>
              );
            })}
          </AnimatePresence>
        </div>
      )}

      {/* Modal de Detalle Completo del Turno (GET /api/admin/agenda/turnos/{id}) */}
      <AnimatePresence>
        {(selectedTurnoDetalle || loadingDetalle) && (
          <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              onClick={() => !loadingDetalle && setSelectedTurnoDetalle(null)}
              className="fixed inset-0 bg-black/75 backdrop-blur-xs"
            />

            <motion.div
              initial={{ opacity: 0, scale: 0.96, y: 10 }}
              animate={{ opacity: 1, scale: 1, y: 0 }}
              exit={{ opacity: 0, scale: 0.96 }}
              className="relative z-10 w-full max-w-md bg-bg-surface border border-border-subtle rounded-2xl p-6 shadow-2xl space-y-4"
            >
              {loadingDetalle ? (
                <p className="text-sm text-text-secondary text-center py-6">
                  Cargando detalle del turno...
                </p>
              ) : (
                <>
                  <div className="flex items-start justify-between gap-3 border-b border-border-subtle pb-3">
                    <div>
                      <span className="text-[10px] uppercase tracking-[0.2em] text-gold-primary font-semibold">
                        Detalle de Reserva #{selectedTurnoDetalle.id ?? selectedTurnoDetalle.turnoId}
                      </span>
                      <h3 className="font-serif text-2xl font-semibold text-text-primary">
                        {selectedTurnoDetalle.clienteNombre || selectedTurnoDetalle.nombreCliente}
                      </h3>
                    </div>
                    <button
                      type="button"
                      onClick={() => setSelectedTurnoDetalle(null)}
                      className="text-text-secondary hover:text-text-primary text-sm px-2 py-1 cursor-pointer"
                    >
                      ✕
                    </button>
                  </div>

                  <div className="bg-bg-elevated border border-border-subtle rounded-xl p-4 space-y-2 text-xs">
                    <div className="flex justify-between">
                      <span className="text-text-secondary">Servicio</span>
                      <span className="font-semibold text-text-primary">{selectedTurnoDetalle.servicioNombre}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-text-secondary">Profesional</span>
                      <span className="font-semibold text-gold-primary">{selectedTurnoDetalle.profesionalNombre}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-text-secondary">Fecha y Hora</span>
                      <span className="text-text-primary tabular-nums">
                        {selectedTurnoDetalle.fecha} · {shortTime(selectedTurnoDetalle.horaInicio)} - {shortTime(selectedTurnoDetalle.horaFin)} hs
                      </span>
                    </div>
                    {(selectedTurnoDetalle.telefonoWhatsapp || selectedTurnoDetalle.clienteTelefono) && (
                      <div className="flex justify-between">
                        <span className="text-text-secondary">WhatsApp</span>
                        <span className="text-text-primary">
                          {selectedTurnoDetalle.telefonoWhatsapp || selectedTurnoDetalle.clienteTelefono}
                        </span>
                      </div>
                    )}
                    {selectedTurnoDetalle.clienteEmail && (
                      <div className="flex justify-between">
                        <span className="text-text-secondary">Email</span>
                        <span className="text-text-primary">{selectedTurnoDetalle.clienteEmail}</span>
                      </div>
                    )}

                    {/* Reputación del Cliente (Asistencias / Ausencias) */}
                    {(selectedTurnoDetalle.cantidadAsistencias !== undefined ||
                      selectedTurnoDetalle.cantidadAusencias !== undefined) && (
                        <div className="flex justify-between pt-2 border-t border-border-subtle">
                          <span className="text-text-secondary">Historial del cliente</span>
                          <span className="text-text-primary">
                            <span className="text-emerald-400 font-semibold">
                              {selectedTurnoDetalle.cantidadAsistencias ?? 0} asist.
                            </span>
                            {' / '}
                            <span className="text-red-400 font-semibold">
                              {selectedTurnoDetalle.cantidadAusencias ?? 0} aus.
                            </span>
                          </span>
                        </div>
                      )}

                    {/* Datos de Seña y Pasarela */}
                    {Number(selectedTurnoDetalle.montoSena) > 0 && (
                      <div className="pt-2 border-t border-border-subtle space-y-1.5">
                        <div className="flex items-center justify-between gap-2">
                          <span className="text-text-secondary">Seña</span>
                          <DepositStatusBadge
                            montoSena={selectedTurnoDetalle.montoSena}
                            estadoPago={selectedTurnoDetalle.estadoPago}
                          />
                        </div>
                        {selectedTurnoDetalle.pasarelaPago && (
                          <div className="flex justify-between">
                            <span className="text-text-secondary">Pasarela</span>
                            <span className="text-text-primary">{selectedTurnoDetalle.pasarelaPago}</span>
                          </div>
                        )}
                        {selectedTurnoDetalle.pagoExternoId && (
                          <div className="flex justify-between">
                            <span className="text-text-secondary">ID Transacción</span>
                            <span className="text-text-primary font-mono text-[11px]">
                              {selectedTurnoDetalle.pagoExternoId}
                            </span>
                          </div>
                        )}
                      </div>
                    )}
                    {(() => {
                      const recordatorioEnviado = Boolean(
                        selectedTurnoDetalle.recordatorioEnviado ??
                        selectedTurnoDetalle.notificacionRecordatorioEnviada
                      );
                      const telefonoCliente =
                        selectedTurnoDetalle.telefonoWhatsapp || selectedTurnoDetalle.clienteTelefono || '';

                      return (
                        <div className="pt-2 border-t border-border-subtle space-y-2.5">
                          <div className="flex items-center justify-between gap-2">
                            <span className="text-text-secondary">Recordatorio 24 hs</span>
                            {recordatorioEnviado ? (
                              <span className="inline-flex items-center gap-1 text-[10px] font-semibold px-2.5 py-0.5 rounded-full border bg-emerald-950/60 border-emerald-500/40 text-emerald-300">
                                Recordatorio enviado ✓
                              </span>
                            ) : (
                              <span className="inline-flex items-center gap-1 text-[10px] font-semibold px-2.5 py-0.5 rounded-full border bg-amber-950/60 border-gold-primary/50 text-gold-primary">
                                Pendiente
                              </span>
                            )}
                          </div>

                          {telefonoCliente && (
                            <a
                              href={buildWhatsappResendUrl({
                                telefono: telefonoCliente,
                                turno: selectedTurnoDetalle,
                                origin: window.location.origin,
                              })}
                              target="_blank"
                              rel="noopener noreferrer"
                              className="w-full inline-flex items-center justify-center gap-2 py-2.5 px-3 rounded-lg bg-bg-elevated hover:border-emerald-500/60 border border-border-subtle text-emerald-300 font-semibold text-xs transition-colors"
                            >
                              Reenviar link por WhatsApp
                            </a>
                          )}
                        </div>
                      );
                    })()}
                  </div>

                  {/* Acciones rápidas desde el modal si sigue pendiente/confirmado */}
                  {['CONFIRMADO', 'PENDIENTE_PAGO'].includes(
                    selectedTurnoDetalle.estado || selectedTurnoDetalle.estadoTurno
                  ) && (
                      <div className="flex gap-2 pt-1">
                        <button
                          type="button"
                          disabled={updatingId === (selectedTurnoDetalle.id ?? selectedTurnoDetalle.turnoId)}
                          onClick={(e) =>
                            handleCompletar(selectedTurnoDetalle.id ?? selectedTurnoDetalle.turnoId, e)
                          }
                          className="flex-1 py-2.5 rounded-lg bg-emerald-950/60 hover:bg-emerald-900/70 border border-emerald-500/40 text-emerald-300 font-semibold text-xs cursor-pointer"
                        >
                          ✓ Marcar Completado
                        </button>
                        <button
                          type="button"
                          disabled={updatingId === (selectedTurnoDetalle.id ?? selectedTurnoDetalle.turnoId)}
                          onClick={(e) =>
                            handleAusente(selectedTurnoDetalle.id ?? selectedTurnoDetalle.turnoId, e)
                          }
                          className="flex-1 py-2.5 rounded-lg bg-red-950/50 hover:bg-red-900/60 border border-red-500/40 text-red-300 font-semibold text-xs cursor-pointer"
                        >
                          ✕ Marcar Ausente
                        </button>
                      </div>
                    )}
                </>
              )}
            </motion.div>
          </div>
        )}
      </AnimatePresence>
    </div>
  );
}