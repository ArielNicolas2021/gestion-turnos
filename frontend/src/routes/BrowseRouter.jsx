import { BrowserRouter, Routes, Route, Navigate, Outlet } from 'react-router';
import { useAuth } from '../context/AuthContext';

// Layouts existentes
import AdminLayout from '../layouts/AdminLayout';

// Páginas existentes
import LoginPage from '../pages/auth/LoginPage';
import RegisterPage from '../pages/auth/RegisterPage';
import DailyAgendaPage from '../pages/admin/DailyAgendaPage';
import ServicesManagerPage from '../pages/admin/ServicesManagerPage';
import StaffManagerPage from '../pages/admin/StaffManagerPage';
import ConfigurationPage from '../pages/admin/ConfigurationPage';
import PublicBookingPage from '../pages/public/PublicBookingPage';
import ManageAppointmentPage from '../pages/public/ManageAppointmentPage';
import BookingSuccessPage from '../pages/public/BookingSuccessPage';
import BookingErrorPage from '../pages/public/BookingErrorPage';

const ProtectedRoute = ({ isAllowed, redirectTo = '/login' }) => {
  return isAllowed ? <Outlet /> : <Navigate to={redirectTo} replace />;
};

export function BrowseRouter() {
  const { isAuthenticated } = useAuth();

  return (
    <BrowserRouter>
      <Routes>
        {/* Redirección raíz */}
        <Route path="/" element={<Navigate to="/login" replace />} />

        {/* Rutas Públicas (Clientes finales) */}
        <Route path="/r/:slug" element={<PublicBookingPage />} />
        <Route path="/turno/:token" element={<ManageAppointmentPage />} />
        <Route path="/reserva/exito" element={<BookingSuccessPage />} />
        <Route path="/reserva/error" element={<BookingErrorPage />} />

        {/* Rutas de Autenticación */}
        <Route
          path="/login"
          element={isAuthenticated ? <Navigate to="/admin/agenda" replace /> : <LoginPage />}
        />
        <Route
          path="/register"
          element={isAuthenticated ? <Navigate to="/admin/agenda" replace /> : <RegisterPage />}
        />

        {/* Rutas Privadas (/admin/*) */}
        <Route element={<ProtectedRoute isAllowed={isAuthenticated} />}>
          <Route path="/admin" element={<AdminLayout />}>
            <Route index element={<Navigate to="agenda" replace />} />
            <Route path="agenda" element={<DailyAgendaPage />} />
            <Route path="servicios" element={<ServicesManagerPage />} />
            <Route path="profesionales" element={<StaffManagerPage />} />
            <Route path="configuracion" element={<ConfigurationPage />} />
          </Route>
        </Route>

        {/* Fallback */}
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    </BrowserRouter>
  );
}

export default BrowseRouter;