import { useState } from 'react';
import { AuthProvider, useAuth } from './context/AuthContext';
import { Layout, type AppView } from './components/Layout';
import { LoginPage } from './pages/LoginPage';
import { PosPage } from './pages/PosPage';
import { InventoryPage } from './pages/InventoryPage';

function AppRoutes() {
  const { token } = useAuth();
  const [activeView, setActiveView] = useState<AppView>('pos');

  if (!token) {
    return <LoginPage />;
  }

  return (
    <Layout activeView={activeView} onChangeView={setActiveView}>
      {activeView === 'pos' ? <PosPage /> : <InventoryPage />}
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
