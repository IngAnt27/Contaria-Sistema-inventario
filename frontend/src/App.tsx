import { useState } from 'react';
import { AuthProvider, useAuth } from './context/AuthContext';
import { Layout, type AppView } from './components/Layout';
import { LoginPage } from './pages/LoginPage';
import { DashboardPage } from './pages/DashboardPage';
import { PosPage } from './pages/PosPage';
import { SalesPage } from './pages/SalesPage';
import { InventoryPage } from './pages/InventoryPage';
import { PurchasesPage } from './pages/PurchasesPage';
import { CatalogPage } from './pages/CatalogPage';
import { ClientsPage } from './pages/ClientsPage';
import { SuppliersPage } from './pages/SuppliersPage';
import { UsersPage } from './pages/UsersPage';
import { SettingsPage } from './pages/SettingsPage';

function AppRoutes() {
  const { token } = useAuth();
  const [activeView, setActiveView] = useState<AppView>('pos');

  if (!token) {
    return <LoginPage />;
  }

  return (
    <Layout activeView={activeView} onChangeView={setActiveView}>
      {activeView === 'dashboard' && <DashboardPage />}
      {activeView === 'pos' && <PosPage />}
      {activeView === 'sales' && <SalesPage />}
      {activeView === 'inventory' && <InventoryPage />}
      {activeView === 'clients' && <ClientsPage />}
      {activeView === 'purchases' && <PurchasesPage />}
      {activeView === 'suppliers' && <SuppliersPage />}
      {activeView === 'catalog' && <CatalogPage />}
      {activeView === 'users' && <UsersPage />}
      {activeView === 'settings' && <SettingsPage />}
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
