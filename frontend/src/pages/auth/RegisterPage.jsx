import { useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { authService } from '../../services/authService';
import { useAuth } from '../../context/AuthContext';
import { AuthLayout } from '../../components/auth/AuthLayout';
import { FormField } from '../../components/ui/FormField';

export default function RegisterPage() {
  const navigate = useNavigate();
  const { saveSession } = useAuth();

  const [form, setForm] = useState({
    nombreComercial: '',
    telefonoNotificaciones: '',
    email: '',
    password: '',
  });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleChange = (e) => {
    setForm((prev) => ({ ...prev, [e.target.name]: e.target.value }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      // POST /api/auth/register -> devuelve 201 Created con AuthResponse y JWT
      const authResponse = await authService.register(form);
      saveSession(authResponse);
      navigate('/admin', { replace: true });
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthLayout
      title="Crea tu cuenta"
      subtitle="Configura tu local y obtén tu link de reservas en minutos"
    >
      <form onSubmit={handleSubmit} className="space-y-4">
        {error && (
          <div role="alert" className="rounded-lg bg-red-950/50 border border-red-500/40 px-4 py-3 text-xs text-red-200">
            {error}
          </div>
        )}

        <FormField
          id="nombreComercial"
          label="Nombre de la Barbería / Local"
          placeholder="Ej. Barbería El Clásico"
          maxLength={120}
          value={form.nombreComercial}
          onChange={handleChange}
          autoComplete="organization"
        />

        <FormField
          id="telefonoNotificaciones"
          label="WhatsApp para notificaciones"
          type="tel"
          placeholder="Ej. 1166778899"
          maxLength={30}
          value={form.telefonoNotificaciones}
          onChange={handleChange}
          autoComplete="tel"
        />

        <FormField
          id="email"
          label="Correo electrónico"
          type="email"
          placeholder="dueno@elclasico.com"
          maxLength={150}
          value={form.email}
          onChange={handleChange}
          autoComplete="email"
        />

        <FormField
          id="password"
          label="Contraseña (mín. 8 caracteres)"
          type="password"
          placeholder="••••••••"
          minLength={8}
          maxLength={72}
          value={form.password}
          onChange={handleChange}
          autoComplete="new-password"
        />

        <button
          type="submit"
          disabled={loading}
          className="w-full mt-2 rounded-lg bg-gold-primary hover:bg-gold-hover disabled:opacity-50 text-bg-base font-bold text-sm py-3 px-4 transition-colors cursor-pointer"
        >
          {loading ? 'Creando comercio...' : 'Registrar Comercio'}
        </button>
      </form>

      <p className="mt-6 text-center text-sm text-text-secondary">
        ¿Ya tienes una cuenta?{' '}
        <Link to="/login" className="text-gold-primary hover:text-gold-hover font-medium underline-offset-4 hover:underline">
          Inicia sesión
        </Link>
      </p>
    </AuthLayout>
  );
}