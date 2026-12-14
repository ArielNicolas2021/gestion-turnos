import { useParams } from 'react-router';
import { motion, AnimatePresence } from 'motion/react';
import { usePublicBooking } from '../../hooks/usePublicBooking';
import { FormField } from '../../components/ui/FormField';
import { BookingConfirmationCard } from '../../components/booking/BookingConfirmationCard';

const formatTime24 = (isoTime) => (isoTime ? isoTime.slice(0, 5) : '');

export default function PublicBookingPage() {
  const { slug } = useParams();
  const {
    comercio,
    servicios,
    loadingComercio,
    selectedServicio,
    setSelectedServicio,
    selectedFecha,
    setSelectedFecha,
    minDate,
    disponibilidad,
    loadingSlots,
    selectedProfesionalId,
    handleSelectProfesional,
    selectedSlot,
    setSelectedSlot,
    cliente,
    setCliente,
    submitting,
    reservaConfirmada,
    error,
    submitReserva,
    resetFlow,
  } = usePublicBooking(slug);

  const profesionales = disponibilidad?.profesionalesDisponibles || [];
  const slots = disponibilidad?.slotsDisponibles || [];

  return (
    <div className="min-h-screen bg-bg-base text-text-primary py-6 px-4 sm:py-10">
      <div className="max-w-lg mx-auto space-y-6">
        {/* Cabecera con nombreComercial real */}
        <header className="text-center space-y-1">
          <span className="text-[11px] font-semibold uppercase tracking-[0.22em] text-gold-primary">
            Reserva Online
          </span>
          <h1 className="font-serif text-3xl sm:text-4xl font-semibold text-text-primary">
            {comercio?.nombreComercial || (loadingComercio ? 'Cargando...' : slug)}
          </h1>
          <p className="text-xs text-text-secondary">
            Agenda tu turno en 3 simples pasos
          </p>
        </header>

        {error && (
          <div role="alert" className="rounded-xl bg-red-950/50 border border-red-500/40 px-4 py-3 text-xs text-red-200">
            {error}
          </div>
        )}

        {reservaConfirmada ? (
          <BookingConfirmationCard
            reserva={reservaConfirmada}
            onNewBooking={resetFlow}
          />
        ) : (
          <div className="space-y-5">
            {/* ================= PASO 1: SERVICIO Y FECHA ================= */}
            <section className="bg-bg-surface border border-border-subtle rounded-2xl p-5 space-y-4">
              <div className="flex items-center gap-2.5">
                <span className="w-6 h-6 rounded-full bg-gold-primary text-bg-base font-bold text-xs flex items-center justify-center">
                  1
                </span>
                <h2 className="font-serif text-xl font-semibold text-text-primary">
                  Elige servicio y día
                </h2>
              </div>

              {loadingComercio ? (
                <p className="text-xs text-text-secondary">Cargando servicios...</p>
              ) : servicios.length === 0 ? (
                <p className="text-xs text-text-secondary">
                  Este local aún no tiene servicios disponibles.
                </p>
              ) : (
                <div className="space-y-2">
                  {servicios.map((servicio) => {
                    const isSelected = selectedServicio?.id === servicio.id;
                    return (
                      <motion.button
                        key={servicio.id}
                        type="button"
                        whileTap={{ scale: 0.99 }}
                        onClick={() => setSelectedServicio(servicio)}
                        className={`w-full text-left p-3.5 rounded-xl border transition-colors cursor-pointer flex items-start justify-between gap-3 ${isSelected
                            ? 'bg-bg-elevated border-gold-primary'
                            : 'bg-bg-base/50 border-border-subtle hover:border-border-subtle/80'
                          }`}
                      >
                        <div className="min-w-0">
                          <p className="font-semibold text-sm text-text-primary">
                            {servicio.nombre}
                          </p>
                          {servicio.descripcionBreve && (
                            <p className="text-xs text-text-secondary/90 mt-0.5 line-clamp-2">
                              {servicio.descripcionBreve}
                            </p>
                          )}
                          <p className="text-xs text-text-secondary mt-1">
                            {servicio.duracionMinutos} min
                            {Number(servicio.montoSena) > 0 && ` · Seña $${servicio.montoSena}`}
                          </p>
                        </div>

                        <div className="text-right shrink-0">
                          <span className="font-bold text-sm text-gold-primary">
                            ${servicio.precioTotal}
                          </span>
                        </div>
                      </motion.button>
                    );
                  })}
                </div>
              )}

              {/* Selector de Fecha */}
              <div className="pt-2">
                <label
                  htmlFor="fechaReserva"
                  className="block text-xs font-medium uppercase tracking-wider text-text-secondary mb-1.5"
                >
                  Fecha del turno
                </label>
                <input
                  id="fechaReserva"
                  type="date"
                  min={minDate}
                  value={selectedFecha}
                  onChange={(e) => setSelectedFecha(e.target.value)}
                  className="w-full rounded-xl bg-bg-elevated border border-border-subtle px-3.5 py-2.5 text-sm text-text-primary focus:outline-none focus:border-gold-primary"
                />
              </div>
            </section>

            {/* ================= PASO 2: PROFESIONAL ================= */}
            <AnimatePresence>
              {selectedServicio && selectedFecha && (
                <motion.section
                  initial={{ opacity: 0, y: 10 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0 }}
                  className="bg-bg-surface border border-border-subtle rounded-2xl p-5 space-y-3.5"
                >
                  <div className="flex items-center gap-2.5">
                    <span className="w-6 h-6 rounded-full bg-gold-primary text-bg-base font-bold text-xs flex items-center justify-center">
                      2
                    </span>
                    <h2 className="font-serif text-xl font-semibold text-text-primary">
                      Profesional
                    </h2>
                  </div>

                  {loadingSlots && !disponibilidad ? (
                    <p className="text-xs text-text-secondary">Consultando disponibilidad...</p>
                  ) : profesionales.length === 0 ? (
                    <p className="text-xs text-text-secondary">
                      No hay profesionales atendiendo en la fecha seleccionada. Prueba otro día.
                    </p>
                  ) : profesionales.length === 1 ? (
                    <div className="p-3.5 rounded-xl bg-bg-elevated border border-gold-primary flex items-center justify-between">
                      <div>
                        <p className="text-sm font-semibold text-text-primary">
                          {profesionales[0].nombre}
                        </p>
                        <p className="text-xs text-text-secondary">
                          {profesionales[0].especialidad || 'Profesional asignado'}
                        </p>
                      </div>
                      <span className="text-[11px] font-semibold text-gold-primary bg-gold-primary/10 px-2.5 py-1 rounded-full">
                        Disponible
                      </span>
                    </div>
                  ) : (
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                      <button
                        type="button"
                        onClick={() => handleSelectProfesional(null)}
                        className={`p-3 rounded-xl border text-left transition-colors cursor-pointer ${selectedProfesionalId === null
                            ? 'bg-bg-elevated border-gold-primary'
                            : 'bg-bg-base/50 border-border-subtle hover:border-border-subtle/80'
                          }`}
                      >
                        <p className="text-sm font-semibold text-gold-primary">
                          Me da igual
                        </p>
                        <p className="text-[11px] text-text-secondary">
                          Primer disponible
                        </p>
                      </button>

                      {profesionales.map((prof) => {
                        const active = selectedProfesionalId === prof.id;
                        return (
                          <button
                            key={prof.id}
                            type="button"
                            onClick={() => handleSelectProfesional(prof.id)}
                            className={`p-3 rounded-xl border text-left transition-colors cursor-pointer ${active
                                ? 'bg-bg-elevated border-gold-primary'
                                : 'bg-bg-base/50 border-border-subtle hover:border-border-subtle/80'
                              }`}
                          >
                            <p className="text-sm font-semibold text-text-primary truncate">
                              {prof.nombre}
                            </p>
                            <p className="text-[11px] text-text-secondary truncate">
                              {prof.especialidad || 'Profesional'}
                            </p>
                          </button>
                        );
                      })}
                    </div>
                  )}
                </motion.section>
              )}
            </AnimatePresence>

            {/* ================= PASO 3: HORARIO Y DATOS ================= */}
            <AnimatePresence>
              {selectedServicio && profesionales.length > 0 && (
                <motion.section
                  initial={{ opacity: 0, y: 10 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0 }}
                  className="bg-bg-surface border border-border-subtle rounded-2xl p-5 space-y-4"
                >
                  <div className="flex items-center gap-2.5">
                    <span className="w-6 h-6 rounded-full bg-gold-primary text-bg-base font-bold text-xs flex items-center justify-center">
                      3
                    </span>
                    <h2 className="font-serif text-xl font-semibold text-text-primary">
                      Elige horario y confirma
                    </h2>
                  </div>

                  {loadingSlots ? (
                    <p className="text-xs text-text-secondary">Actualizando horarios libres...</p>
                  ) : slots.length === 0 ? (
                    <p className="text-xs text-text-secondary">
                      No quedan horarios libres para esta selección. Prueba con otro día o profesional.
                    </p>
                  ) : (
                    <div className="grid grid-cols-3 sm:grid-cols-4 gap-2">
                      {slots.map((slot) => {
                        const isSelected = selectedSlot?.horaInicio === slot.horaInicio;
                        return (
                          <motion.button
                            key={slot.horaInicio}
                            type="button"
                            whileTap={{ scale: 0.95 }}
                            onClick={() => setSelectedSlot(slot)}
                            className={`py-2.5 px-2 rounded-xl border text-xs font-semibold tabular-nums transition-colors cursor-pointer ${isSelected
                                ? 'bg-gold-primary border-gold-primary text-bg-base font-bold'
                                : 'bg-bg-elevated border-border-subtle text-text-primary hover:border-gold-primary/60'
                              }`}
                          >
                            {formatTime24(slot.horaInicio)} hs
                          </motion.button>
                        );
                      })}
                    </div>
                  )}

                  {/* Formulario de Datos al tocar un slot */}
                  <AnimatePresence>
                    {selectedSlot && (
                      <motion.form
                        initial={{ opacity: 0, height: 0 }}
                        animate={{ opacity: 1, height: 'auto' }}
                        exit={{ opacity: 0, height: 0 }}
                        onSubmit={submitReserva}
                        className="pt-3 border-t border-border-subtle space-y-3.5 overflow-hidden"
                      >
                        <FormField
                          id="nombreCliente"
                          label="Tu nombre y apellido"
                          placeholder="Ej. Mateo Gómez"
                          value={cliente.nombreCliente}
                          onChange={(e) =>
                            setCliente((p) => ({ ...p, nombreCliente: e.target.value }))
                          }
                          autoComplete="name"
                        />

                        <FormField
                          id="telefonoWhatsapp"
                          label="WhatsApp (para enviarte el enlace)"
                          type="tel"
                          placeholder="Ej. 1166778899"
                          value={cliente.telefonoWhatsapp}
                          onChange={(e) =>
                            setCliente((p) => ({ ...p, telefonoWhatsapp: e.target.value }))
                          }
                          autoComplete="tel"
                        />

                        <FormField
                          id="emailCliente"
                          label="Email (opcional)"
                          type="email"
                          placeholder="mateo@email.com"
                          required={false}
                          value={cliente.emailCliente}
                          onChange={(e) =>
                            setCliente((p) => ({ ...p, emailCliente: e.target.value }))
                          }
                          autoComplete="email"
                        />

                        {comercio?.horasMinimasCancelacion > 0 && Number(selectedServicio.montoSena) > 0 && (
                          <p className="text-[11px] text-text-secondary">
                            Cancelación sin cargo hasta {comercio.horasMinimasCancelacion} hs antes del turno.
                          </p>
                        )}

                        <motion.button
                          type="submit"
                          whileTap={{ scale: 0.98 }}
                          disabled={submitting}
                          className="w-full rounded-xl bg-gold-primary hover:bg-gold-hover disabled:opacity-50 text-bg-base font-bold text-sm py-3.5 px-4 transition-colors cursor-pointer"
                        >
                          {submitting
                            ? 'Confirmando turno...'
                            : `Confirmar turno · ${formatTime24(selectedSlot.horaInicio)} hs`}
                        </motion.button>
                      </motion.form>
                    )}
                  </AnimatePresence>
                </motion.section>
              )}
            </AnimatePresence>
          </div>
        )}
      </div>
    </div>
  );
}