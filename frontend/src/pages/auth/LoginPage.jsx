import { useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { authService } from '../../services/authService';
import { useAuth } from '../../context/AuthContext';
import { AuthLayout } from '../../components/auth/AuthLayout';
import { FormField } from '../../components/ui/FormField';

export default function LoginPage() {
  const navigate = useNavigate();
  const { saveSession } = useAuth();

  const [form, setForm] = useState({ email: '', password: '' });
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
      const authResponse = await authService.login(form);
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
      title="Bienvenido de nuevo"
      subtitle="Ingresa a tu panel para gestionar tu agenda y señas"
    >
      <form onSubmit={handleSubmit} className="space-y-4">
        {error && (
          <div role="alert" className="rounded-lg bg-red-950/50 border border-red-500/40 px-4 py-3 text-xs text-red-200">
            {error}
          </div>
        )}

        <FormField
          id="email"
          label="Correo electrónico"
          type="email"
          placeholder="dueno@tubarberia.com"
          value={form.email}
          onChange={handleChange}
          autoComplete="email"
        />

        <FormField
          id="password"
          label="Contraseña"
          type="password"
          placeholder="••••••••"
          value={form.password}
          onChange={handleChange}
          autoComplete="current-password"
        />

        <button
          type="submit"
          disabled={loading}
          className="w-full mt-2 rounded-lg bg-gold-primary hover:bg-gold-hover disabled:opacity-50 text-bg-base font-bold text-sm py-3 px-4 transition-colors cursor-pointer"
        >
          {loading ? 'Ingresando...' : 'Iniciar Sesión'}
        </button>
      </form>

      <p className="mt-6 text-center text-sm text-text-secondary">
        ¿Aún no tienes cuenta?{' '}
        <Link to="/register" className="text-gold-primary hover:text-gold-hover font-medium underline-offset-4 hover:underline">
          Registra tu comercio
        </Link>
      </p>
    </AuthLayout>
  );
}