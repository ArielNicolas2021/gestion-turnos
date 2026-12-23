import { useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'motion/react';
import { configuracionPagosService } from '../../services/configuracionPagosService';
import { configuracionNotificacionesService } from '../../services/configuracionNotificacionesService';
import { FormField } from '../../components/ui/FormField';
import { sanitizeWhatsapp, validateWhatsappConArea } from '../../utils/whatsapp';

const hasValidPrefix = (value) =>
  value.startsWith('APP_USR-') || value.startsWith('TEST-');

function WhatsappAlertsSection() {
  const [telefono, setTelefono] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  useEffect(() => {
    configuracionNotificacionesService
      .getConfiguracion()
      .then((data) => {
        if (data?.telefonoNotificaciones) {
          setTelefono(data.telefonoNotificaciones);
        }
      })
      .catch(() => { })
      .finally(() => setLoading(false));
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccessMsg('');

    const validationError = validateWhatsappConArea(telefono);
    if (validationError) {
      setError(validationError);
      return;
    }

    const sanitized = sanitizeWhatsapp(telefono);
    setSaving(true);
    try {
      await configuracionNotificacionesService.guardarTelefonoAlertas({
        telefonoNotificaciones: sanitized,
      });
      setTelefono(sanitized);
      setSuccessMsg('WhatsApp de alertas guardado correctamente.');
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  };

  return (
    <section className="bg-bg-surface border border-border-subtle rounded-2xl p-5 sm:p-6 space-y-4">
      <div className="pb-3 border-b border-border-subtle">
        <h3 className="font-serif text-xl font-semibold text-text-primary">
          Alertas por WhatsApp
        </h3>
        <p className="text-xs text-text-secondary mt-0.5">
          Recibí avisos instantáneos cuando se confirme o cancele un turno.
        </p>
      </div>

      {loading ? (
        <p className="text-xs text-text-secondary">Cargando configuración de alertas...</p>
      ) : (
        <form onSubmit={handleSubmit} className="space-y-4">
          <AnimatePresence>
            {error && (
              <motion.div
                initial={{ opacity: 0, y: -4 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0 }}
                role="alert"
                className="rounded-xl bg-red-950/50 border border-red-500/40 px-4 py-3 text-xs text-red-200"
              >
                {error}
              </motion.div>
            )}

            {successMsg && (
              <motion.div
                initial={{ opacity: 0, y: -4 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0 }}
                role="status"
                className="rounded-xl bg-emerald-950/50 border border-emerald-500/40 px-4 py-3 text-xs text-emerald-200"
              >
                {successMsg}
              </motion.div>
            )}
          </AnimatePresence>

          <div className="flex flex-col gap-1.5">
            <label
              htmlFor="telefonoNotificaciones"
              className="text-xs font-medium uppercase tracking-wider text-text-secondary"
            >
              WhatsApp para recibir alertas de turnos
            </label>
            <input
              id="telefonoNotificaciones"
              name="telefonoNotificaciones"
              type="tel"
              inputMode="tel"
              value={telefono}
              onChange={(e) => setTelefono(e.target.value)}
              placeholder="Ej. 5491166778899 (con código de área)"
              maxLength={30}
              required
              autoComplete="tel"
              className="w-full max-w-md rounded-lg bg-bg-elevated border border-border-subtle px-3.5 py-2.5 text-sm text-text-primary placeholder:text-text-secondary/50 focus:outline-none focus:border-gold-primary transition-colors tabular-nums"
            />
            <span className="text-[11px] text-text-secondary">
              Incluí el código de país y área sin espacios ni guiones (ej.{' '}
              <code className="text-gold-primary">54911...</code>).
            </span>
          </div>

          <motion.button
            type="submit"
            whileTap={{ scale: 0.98 }}
            disabled={saving}
            className="w-full sm:w-auto rounded-xl bg-gold-primary hover:bg-gold-hover disabled:opacity-50 text-bg-base font-bold text-sm py-2.5 px-5 transition-colors cursor-pointer"
          >
            {saving ? 'Guardando...' : 'Guardar número de alertas'}
          </motion.button>
        </form>
      )}
    </section>
  );
}

export default function ConfigurationPage() {
  const [estadoPagos, setEstadoPagos] = useState(null);
  const [form, setForm] = useState({ mpAccessToken: '', mpPublicKey: '' });
  const [showToken, setShowToken] = useState(false);

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  useEffect(() => {
    configuracionPagosService
      .getEstadoPagos()
      .then((data) => {
        setEstadoPagos(data);
        if (data?.mpPublicKey) {
          setForm((prev) => ({ ...prev, mpPublicKey: data.mpPublicKey }));
        }
      })
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  }, []);

  const handleChange = (e) => {
    setForm((prev) => ({ ...prev, [e.target.name]: e.target.value }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccessMsg('');

    const mpAccessToken = form.mpAccessToken.trim();
    const mpPublicKey = form.mpPublicKey.trim();

    if (!hasValidPrefix(mpAccessToken) || !hasValidPrefix(mpPublicKey)) {
      setError('Ambas credenciales deben iniciar con APP_USR- o TEST-.');
      return;
    }

    if (mpAccessToken === mpPublicKey) {
      setError('El Access Token y la Public Key no pueden ser idénticos.');
      return;
    }

    setSaving(true);
    try {
      const response = await configuracionPagosService.guardarCredenciales({
        mpAccessToken,
        mpPublicKey,
      });
      setEstadoPagos(response);
      setSuccessMsg(response.mensaje || 'Credenciales vinculadas correctamente.');
      setForm({ mpAccessToken: '', mpPublicKey: response.mpPublicKey || mpPublicKey });
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h2 className="font-serif text-2xl sm:text-3xl font-semibold text-text-primary">
          Configuración
        </h2>
        <p className="text-xs text-text-secondary mt-0.5">
          Administra los medios de cobro para confirmar turnos con seña automáticamente y tus alertas.
        </p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Sección principal: Cobro de Señas (Mercado Pago) */}
        <section className="lg:col-span-7 bg-bg-surface border border-border-subtle rounded-2xl p-5 sm:p-6 space-y-5">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 pb-4 border-b border-border-subtle">
            <div>
              <h3 className="font-serif text-xl font-semibold text-text-primary">
                Cobro de Señas (Mercado Pago)
              </h3>
              <p className="text-xs text-text-secondary mt-0.5">
                El dinero de cada seña ingresa directo a tu cuenta sin intermediarios.
              </p>
            </div>

            {!loading && estadoPagos && (
              <span
                className={`inline-flex items-center gap-1.5 self-start sm:self-auto px-3 py-1 rounded-full text-[11px] font-semibold uppercase tracking-wider border shrink-0 ${estadoPagos.vinculado
                    ? 'bg-emerald-950/60 border-emerald-500/40 text-emerald-300'
                    : 'bg-bg-elevated border-border-subtle text-text-secondary'
                  }`}
              >
                <span
                  className={`w-1.5 h-1.5 rounded-full ${estadoPagos.vinculado ? 'bg-emerald-400' : 'bg-text-secondary'
                    }`}
                />
                {estadoPagos.vinculado ? 'Vinculado' : 'No vinculado'}
              </span>
            )}
          </div>

          {loading ? (
            <p className="text-sm text-text-secondary">Consultando estado de vinculación...</p>
          ) : (
            <>
              {/* Resumen de cuenta actualmente vinculada */}
              {estadoPagos?.vinculado && (
                <div className="bg-bg-elevated border border-border-subtle rounded-xl p-4 space-y-1.5 text-xs">
                  <div className="flex justify-between gap-2">
                    <span className="text-text-secondary">Pasarela activa</span>
                    <span className="font-semibold text-gold-primary">
                      {estadoPagos.pasarelaActiva}
                    </span>
                  </div>
                  {estadoPagos.mercadoPagoNickname && (
                    <div className="flex justify-between gap-2">
                      <span className="text-text-secondary">Cuenta verificada</span>
                      <span className="font-semibold text-text-primary">
                        {estadoPagos.mercadoPagoNickname}
                      </span>
                    </div>
                  )}
                  <div className="flex justify-between gap-2">
                    <span className="text-text-secondary">Access Token guardado</span>
                    <span className="font-mono text-text-primary">
                      {estadoPagos.mpAccessTokenEnmascarado}
                    </span>
                  </div>
                  <div className="flex justify-between gap-2">
                    <span className="text-text-secondary">Public Key guardada</span>
                    <span className="font-mono text-text-primary truncate max-w-[200px]">
                      {estadoPagos.mpPublicKey}
                    </span>
                  </div>
                </div>
              )}

              <AnimatePresence>
                {error && (
                  <motion.div
                    initial={{ opacity: 0, y: -4 }}
                    animate={{ opacity: 1, y: 0 }}
                    exit={{ opacity: 0 }}
                    role="alert"
                    className="rounded-xl bg-red-950/50 border border-red-500/40 px-4 py-3 text-xs text-red-200"
                  >
                    {error}
                  </motion.div>
                )}

                {successMsg && (
                  <motion.div
                    initial={{ opacity: 0, y: -4 }}
                    animate={{ opacity: 1, y: 0 }}
                    exit={{ opacity: 0 }}
                    role="status"
                    className="rounded-xl bg-emerald-950/50 border border-emerald-500/40 px-4 py-3 text-xs text-emerald-200"
                  >
                    {successMsg}
                  </motion.div>
                )}
              </AnimatePresence>

              <form onSubmit={handleSubmit} className="space-y-4">
                <div className="flex flex-col gap-1.5">
                  <div className="flex items-center justify-between">
                    <label
                      htmlFor="mpAccessToken"
                      className="text-xs font-medium uppercase tracking-wider text-text-secondary"
                    >
                      Access Token
                    </label>
                    <button
                      type="button"
                      onClick={() => setShowToken((prev) => !prev)}
                      className="text-[11px] text-gold-primary hover:text-gold-hover cursor-pointer"
                    >
                      {showToken ? 'Ocultar' : 'Mostrar'}
                    </button>
                  </div>
                  <input
                    id="mpAccessToken"
                    name="mpAccessToken"
                    type={showToken ? 'text' : 'password'}
                    value={form.mpAccessToken}
                    onChange={handleChange}
                    placeholder="APP_USR-... o TEST-..."
                    maxLength={255}
                    required
                    autoComplete="off"
                    className="w-full rounded-lg bg-bg-elevated border border-border-subtle px-3.5 py-2.5 text-sm font-mono text-text-primary placeholder:text-text-secondary/50 focus:outline-none focus:border-gold-primary transition-colors"
                  />
                </div>

                <FormField
                  id="mpPublicKey"
                  label="Public Key"
                  placeholder="APP_USR-... o TEST-..."
                  maxLength={255}
                  value={form.mpPublicKey}
                  onChange={handleChange}
                  autoComplete="off"
                />

                <motion.button
                  type="submit"
                  whileTap={{ scale: 0.98 }}
                  disabled={saving}
                  className="w-full rounded-xl bg-gold-primary hover:bg-gold-hover disabled:opacity-50 text-bg-base font-bold text-sm py-3 px-4 transition-colors cursor-pointer"
                >
                  {saving
                    ? 'Verificando credenciales...'
                    : estadoPagos?.vinculado
                      ? 'Actualizar credenciales'
                      : 'Vincular Mercado Pago'}
                </motion.button>
              </form>
            </>
          )}
        </section>

        {/* Guía breve de obtención del Access Token */}
        <aside className="lg:col-span-5 bg-bg-surface border border-border-subtle rounded-2xl p-5 sm:p-6 h-fit space-y-4">
          <h3 className="font-serif text-xl font-semibold text-gold-primary">
            ¿Dónde encuentro mis credenciales?
          </h3>

          <ol className="space-y-3 text-xs text-text-secondary list-decimal list-inside leading-relaxed">
            <li>
              Ingresá a{' '}
              <a
                href="https://www.mercadopago.com.ar/developers/panel/app"
                target="_blank"
                rel="noopener noreferrer"
                className="text-gold-primary hover:text-gold-hover underline underline-offset-2"
              >
                Mercado Pago Developers
              </a>{' '}
              con la cuenta de tu comercio.
            </li>
            <li>
              Seleccioná tu aplicación (o creá una nueva de tipo <strong className="text-text-primary">Pagos online</strong>).
            </li>
            <li>
              En el menú lateral, abrí <strong className="text-text-primary">Credenciales de producción</strong> (o de prueba si estás testeando).
            </li>
            <li>
              Copiá el <strong className="text-text-primary">Access Token</strong> y la <strong className="text-text-primary">Public Key</strong> (ambos empiezan con <code className="text-gold-primary">APP_USR-</code> o <code className="text-gold-primary">TEST-</code>) y pegalos aquí.
            </li>
          </ol>

          <div className="rounded-xl bg-bg-elevated border border-border-subtle p-3.5 text-[11px] text-text-secondary">
            Por seguridad, nunca compartas tu <strong className="text-text-primary">Access Token</strong> por chat ni redes sociales. Al guardarlo, se almacena protegido y solo verás sus últimos dígitos.
          </div>
        </aside>
      </div>

      {/* Alertas por WhatsApp */}
      <WhatsappAlertsSection />
    </div>
  );
}