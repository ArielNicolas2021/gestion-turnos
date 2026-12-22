import { useState, useEffect, useCallback } from 'react';
import { publicBookingService } from '../services/publicBookingService';

const getTodayIsoLocal = () => {
  const now = new Date();
  const offset = now.getTimezoneOffset() * 60000;
  return new Date(now.getTime() - offset).toISOString().split('T')[0];
};

export function usePublicBooking(slug) {
  const [comercio, setComercio] = useState(null);
  const [servicios, setServicios] = useState([]);
  const [loadingComercio, setLoadingComercio] = useState(true);

  // Paso 1: Servicio y Fecha
  const [selectedServicio, setSelectedServicio] = useState(null);
  const [selectedFecha, setSelectedFecha] = useState(getTodayIsoLocal);

  // Paso 2: Disponibilidad y Profesional (null = "Me da igual")
  const [disponibilidad, setDisponibilidad] = useState(null);
  const [loadingSlots, setLoadingSlots] = useState(false);
  const [selectedProfesionalId, setSelectedProfesionalId] = useState(null);

  // Paso 3: Slot y Datos Cliente
  const [selectedSlot, setSelectedSlot] = useState(null);
  const [cliente, setCliente] = useState({
    nombreCliente: '',
    telefonoWhatsapp: '',
    emailCliente: '',
  });

  // Estado de envío y confirmación
  const [submitting, setSubmitting] = useState(false);
  const [reservaConfirmada, setReservaConfirmada] = useState(null);
  const [error, setError] = useState('');

  // Cargar datos del comercio y sus servicios desde GET /api/public/{slug}
  useEffect(() => {
    if (!slug) return;
    setLoadingComercio(true);
    setError('');

    publicBookingService
      .getComercioPublico(slug)
      .then((data) => {
        setComercio({
          nombreComercial: data.nombreComercial,
          slugUrl: data.slugUrl,
          horasMinimasCancelacion: data.horasMinimasCancelacion,
        });
        const activos = Array.isArray(data.servicios)
          ? data.servicios.filter((s) => s.activo !== false)
          : [];
        setServicios(activos);
      })
      .catch((err) => setError(err.message))
      .finally(() => setLoadingComercio(false));
  }, [slug]);

  const fetchDisponibilidad = useCallback(
    async (servicioId, fecha, profId = null, isInitialForDate = false) => {
      if (!servicioId || !fecha) return;
      setLoadingSlots(true);
      setError('');
      setSelectedSlot(null);

      try {
        const data = await publicBookingService.getDisponibilidad(slug, {
          servicioId,
          fecha,
          profesionalId: profId,
        });
        setDisponibilidad(data);

        if (isInitialForDate) {
          const profs = data.profesionalesDisponibles || [];
          if (profs.length === 1) {
            setSelectedProfesionalId(profs[0].id);
          } else {
            setSelectedProfesionalId(null);
          }
        }
      } catch (err) {
        setError(err.message);
        setDisponibilidad(null);
      } finally {
        setLoadingSlots(false);
      }
    },
    [slug]
  );

  useEffect(() => {
    if (selectedServicio && selectedFecha) {
      fetchDisponibilidad(selectedServicio.id, selectedFecha, null, true);
    }
  }, [selectedServicio, selectedFecha, fetchDisponibilidad]);

  const handleSelectProfesional = (profId) => {
    setSelectedProfesionalId(profId);
    fetchDisponibilidad(selectedServicio.id, selectedFecha, profId, false);
  };

  const submitReserva = async (e) => {
    e.preventDefault();
    if (!selectedServicio || !selectedSlot) return;

    setSubmitting(true);
    setError('');

    const payload = {
      servicioId: selectedServicio.id,
      profesionalId: selectedProfesionalId,
      fecha: selectedFecha,
      horaInicio: selectedSlot.horaInicio,
      nombreCliente: cliente.nombreCliente.trim(),
      telefonoWhatsapp: cliente.telefonoWhatsapp.trim(),
      emailCliente: cliente.emailCliente.trim() || null,
    };

    try {
      const response = await publicBookingService.crearReserva(slug, payload);
      const mpInitPoint = response.initPoint || response.init_point;

      // Si el servicio requiere seña y MP devolvió URL de checkout, redirigir
      if (Number(response.montoSena) > 0 && mpInitPoint) {
        window.location.assign(mpInitPoint);
        return;
      }

      // Si no requiere seña (o no hay checkout), mostrar confirmación directa
      setReservaConfirmada(response);
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };
  const resetFlow = () => {
    setReservaConfirmada(null);
    setSelectedSlot(null);
    setError('');
  };

  return {
    comercio,
    servicios,
    loadingComercio,
    selectedServicio,
    setSelectedServicio,
    selectedFecha,
    setSelectedFecha,
    minDate: getTodayIsoLocal(),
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
  };
}