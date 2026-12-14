import { MotionConfig } from 'motion/react';
import { AuthProvider } from './context/AuthContext';
import BrowseRouter from './routes/BrowseRouter';

export function App() {
  return (
    <MotionConfig reducedMotion="user">
      <AuthProvider>
        <div className="min-h-screen bg-bg-base text-text-primary font-sans antialiased selection:bg-gold-primary selection:text-bg-base">
          <BrowseRouter />
        </div>
      </AuthProvider>
    </MotionConfig>
  );
}

export default App;