import { AuthProvider, useAuth } from './context/AuthContext';
import { Layout } from './components/Layout';
import { LoginPage } from './pages/LoginPage';
import { PosPage } from './pages/PosPage';

function AppRoutes() {
  const { token } = useAuth();
  if (!token) {
    return <LoginPage />;
  }
  return (
    <Layout>
      <PosPage />
    </Layout>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <AppRoutes />
    </AuthProvider>
  );
}
