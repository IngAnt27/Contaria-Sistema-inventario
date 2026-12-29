import { useEffect, useState } from 'react';
import {
  Eye,
  Receipt,
  RefreshCw,
  Search,
} from 'lucide-react';
import { apiFetch } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { TicketModal, type VentaTicketData } from '../components/TicketModal';

interface Venta extends VentaTicketData {
  sucursalId: number;
  turnoCajaId: number;
  clienteId: number;
}

export function SalesPage() {
  const { usuario, sucursalActiva } = useAuth();
  const sucursalId = sucursalActiva?.id ?? 1;
  const puedeAnular = ['ADMIN', 'SUPERVISOR'].includes(usuario?.rol ?? '');

  const [ventas, setVentas] = useState<Venta[]>([]);
  const [cargando, setCargando] = useState(true);
  const [filtro, setFiltro] = useState('');
  const [estadoFiltro, setEstadoFiltro] = useState<'TODAS' | 'COMPLETADA' | 'ANULADA'>('TODAS');
  const [error, setError] = useState<string | null>(null);

  const [ventaActiva, setVentaActiva] = useState<Venta | null>(null);
  const [anulando, setAnulando] = useState(false);

  const cargarVentas = async () => {
    setCargando(true);
    setError(null);
    try {
      const data = await apiFetch<Venta[]>(
        `/api/v1/pos/ventas?sucursalId=${sucursalId}`
      );
      setVentas(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al cargar ventas');
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => {
    cargarVentas();
  }, [sucursalId]);

  const handleAnular = async (ventaId: number) => {
    if (
      !window.confirm(
        '¿Seguro que deseas anular esta venta? El stock se devolverá automáticamente al Kardex.'
      )
    ) {
      return;
    }
    setAnulando(true);
    setError(null);
    try {
      const actualizada = await apiFetch<Venta>(
        `/api/v1/pos/ventas/${ventaId}/anular`,
        { method: 'POST' }
      );
      setVentaActiva(actualizada);
      await cargarVentas();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo anular la venta');
    } finally {
      setAnulando(false);
    }
  };

  const completadas = ventas.filter((v) => v.estado === 'COMPLETADA');
  const totalVendido = completadas.reduce((acc, v) => acc + Number(v.total), 0);
  const totalIva = completadas.reduce((acc, v) => acc + Number(v.impuesto), 0);

  const filtradas = ventas.filter((v) => {
    if (estadoFiltro !== 'TODAS' && v.estado !== estadoFiltro) return false;
    const q = filtro.trim().toLowerCase();
    if (!q) return true;
    return (
      v.numeroComprobante.toLowerCase().includes(q) ||
      v.clienteNombre.toLowerCase().includes(q) ||
      v.clienteNit.toLowerCase().includes(q) ||
      v.usuario.toLowerCase().includes(q)
    );
  });

  return (
    <div className="pos-container">
      {/* KPIs */}
      <div className="kpi-grid">
        <div className="card kpi-card">
          <span className="muted-text">Ventas Completadas</span>
          <strong>{completadas.length}</strong>
        </div>
        <div className="card kpi-card">
          <span className="muted-text">Total Recaudado (Sucursal)</span>
          <strong>Q{totalVendido.toFixed(2)}</strong>
        </div>
        <div className="card kpi-card">
          <span className="muted-text">IVA Generado</span>
          <strong>Q{totalIva.toFixed(2)}</strong>
        </div>
      </div>

      {error && <div className="alert-error">{error}</div>}

      {/* Tabla de Ventas */}
      <div className="card">
        <div className="toolbar">
          <div className="input-icon" style={{ flex: 1, minWidth: 220 }}>
            <Search size={18} />
            <input
              type="text"
              value={filtro}
              onChange={(e) => setFiltro(e.target.value)}
              placeholder="Buscar por ticket (POS-...), cliente, NIT o cajero..."
            />
          </div>

          <select
            className="input-plain"
            style={{ width: 'auto' }}
            value={estadoFiltro}
            onChange={(e) =>
              setEstadoFiltro(e.target.value as 'TODAS' | 'COMPLETADA' | 'ANULADA')
            }
          >
            <option value="TODAS">Todos los estados</option>
            <option value="COMPLETADA">Solo completadas</option>
            <option value="ANULADA">Solo anuladas</option>
          </select>

          <button
            type="button"
            className="btn-secondary btn-sm"
            onClick={cargarVentas}
            disabled={cargando}
          >
            <RefreshCw size={15} />
            Actualizar
          </button>
        </div>

        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Ticket</th>
                <th>Fecha</th>
                <th>Cliente</th>
                <th>Cajero</th>
                <th className="num">IVA</th>
                <th className="num">Total</th>
                <th>Estado</th>
                <th className="num">Acciones</th>
              </tr>
            </thead>
            <tbody>
              {cargando ? (
                <tr>
                  <td colSpan={8} className="empty-cell">
                    Cargando ventas...
                  </td>
                </tr>
              ) : filtradas.length === 0 ? (
                <tr>
                  <td colSpan={8} className="empty-cell">
                    No hay ventas que coincidan con el filtro.
                  </td>
                </tr>
              ) : (
                filtradas.map((v) => (
                  <tr key={v.id}>
                    <td>
                      <div className="cell-title">
                        <Receipt size={15} />
                        <code>{v.numeroComprobante}</code>
                      </div>
                    </td>
                    <td className="muted-text">
                      {new Date(v.fechaVenta).toLocaleString('es-GT')}
                    </td>
                    <td>
                      <strong>{v.clienteNombre}</strong>
                      <div className="muted-text">NIT: {v.clienteNit}</div>
                    </td>
                    <td className="muted-text">{v.usuario}</td>
                    <td className="num muted-text">
                      Q{Number(v.impuesto).toFixed(2)}
                    </td>
                    <td className="num">
                      <strong>Q{Number(v.total).toFixed(2)}</strong>
                    </td>
                    <td>
                      {v.estado === 'COMPLETADA' ? (
                        <span className="badge-open">COMPLETADA</span>
                      ) : (
                        <span className="badge-warn">ANULADA</span>
                      )}
                    </td>
                    <td className="num">
                      <button
                        type="button"
                        className="btn-secondary btn-sm"
                        onClick={() => setVentaActiva(v)}
                      >
                        <Eye size={14} />
                        Ver ticket
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Modal Ticket Térmico */}
      {ventaActiva && (
        <TicketModal
          venta={ventaActiva}
          onClose={() => setVentaActiva(null)}
          puedeAnular={puedeAnular}
          anulando={anulando}
          onAnular={handleAnular}
        />
      )}
    </div>
  );
}
