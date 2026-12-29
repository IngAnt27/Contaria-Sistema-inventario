import type { ReactNode } from 'react';
import {
  BarChart3,
  Boxes,
  Building2,
  LogOut,
  Receipt,
  Settings,
  ShoppingCart,
  Store,
  Tag,
  Truck,
  User,
  UserCog,
  Users,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export type AppView =
  | 'dashboard'
  | 'pos'
  | 'sales'
  | 'inventory'
  | 'purchases'
  | 'catalog'
  | 'clients'
  | 'suppliers'
  | 'users'
  | 'settings';

interface LayoutProps {
  activeView: AppView;
  onChangeView: (view: AppView) => void;
  children: ReactNode;
}

export function Layout({ activeView, onChangeView, children }: LayoutProps) {
  const { usuario, sucursalActiva, setSucursalActiva, logout } = useAuth();
  const puedeGestionar = ['ADMIN', 'SUPERVISOR', 'BODEGUERO'].includes(
    usuario?.rol ?? ''
  );
  const puedeVerReportes = ['ADMIN', 'SUPERVISOR'].includes(usuario?.rol ?? '');
  const esAdmin = usuario?.rol === 'ADMIN';

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="topbar-left">
          <div className="topbar-brand">
            <Store size={20} />
            <span>Contaria POS</span>
          </div>
          <nav className="topbar-nav">
            {puedeVerReportes && (
              <button
                type="button"
                className={`nav-pill ${activeView === 'dashboard' ? 'active' : ''}`}
                onClick={() => onChangeView('dashboard')}
              >
                <BarChart3 size={16} />
                Dashboard
              </button>
            )}
            <button
              type="button"
              className={`nav-pill ${activeView === 'pos' ? 'active' : ''}`}
              onClick={() => onChangeView('pos')}
            >
              <ShoppingCart size={16} />
              Punto de Venta
            </button>
            <button
              type="button"
              className={`nav-pill ${activeView === 'sales' ? 'active' : ''}`}
              onClick={() => onChangeView('sales')}
            >
              <Receipt size={16} />
              Ventas
            </button>
            <button
              type="button"
              className={`nav-pill ${activeView === 'inventory' ? 'active' : ''}`}
              onClick={() => onChangeView('inventory')}
            >
              <Boxes size={16} />
              Inventario &amp; Kardex
            </button>
            <button
              type="button"
              className={`nav-pill ${activeView === 'clients' ? 'active' : ''}`}
              onClick={() => onChangeView('clients')}
            >
              <Users size={16} />
              Clientes
            </button>
            {puedeGestionar && (
              <>
                <button
                  type="button"
                  className={`nav-pill ${activeView === 'purchases' ? 'active' : ''}`}
                  onClick={() => onChangeView('purchases')}
                >
                  <Truck size={16} />
                  Compras
                </button>
                <button
                  type="button"
                  className={`nav-pill ${activeView === 'suppliers' ? 'active' : ''}`}
                  onClick={() => onChangeView('suppliers')}
                >
                  <Building2 size={16} />
                  Proveedores
                </button>
                <button
                  type="button"
                  className={`nav-pill ${activeView === 'catalog' ? 'active' : ''}`}
                  onClick={() => onChangeView('catalog')}
                >
                  <Tag size={16} />
                  Catálogo
                </button>
              </>
            )}
            {esAdmin && (
              <>
                <button
                  type="button"
                  className={`nav-pill ${activeView === 'users' ? 'active' : ''}`}
                  onClick={() => onChangeView('users')}
                >
                  <UserCog size={16} />
                  Usuarios
                </button>
                <button
                  type="button"
                  className={`nav-pill ${activeView === 'settings' ? 'active' : ''}`}
                  onClick={() => onChangeView('settings')}
                >
                  <Settings size={16} />
                  Configuración
                </button>
              </>
            )}
          </nav>
        </div>

        <div className="topbar-right">
          {usuario && usuario.sucursales.length > 0 && (
            <select
              className="branch-select"
              value={sucursalActiva?.id ?? ''}
              onChange={(e) => {
                const found = usuario.sucursales.find(
                  (s) => s.id === Number(e.target.value)
                );
                if (found) setSucursalActiva(found);
              }}
            >
              {usuario.sucursales.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.nombre}
                </option>
              ))}
            </select>
          )}

          <div className="user-chip">
            <User size={15} />
            <span>{usuario?.nombreCompleto || usuario?.username}</span>
            <small>{usuario?.rol}</small>
          </div>

          <button type="button" className="btn-secondary btn-sm" onClick={logout}>
            <LogOut size={15} />
            Salir
          </button>
        </div>
      </header>

      <main className="main-content">{children}</main>
    </div>
  );
}
