import { useEffect, useState } from 'react';
import { BarChart3, Download, RefreshCw } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

interface MetodoPagoResumen {
  metodo: string;
  cantidad: number;
  total: number;
}

interface TopProductoResumen {
  productoNombre: string;
  presentacionNombre: string;
  unidadesVendidas: number;
  totalVendido: number;
}

interface DashboardResumen {
  desde: string;
  hasta: string;
  cantidadVentas: number;
  totalVentas: number;
  ticketPromedio: number;
  costoEstimado: number;
  utilidadEstimada: number;
  margenPorcentaje: number;
  porMetodoPago: MetodoPagoResumen[];
  topProductos: TopProductoResumen[];
}

function toIsoDate(d: Date): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

export function DashboardPage() {
  const { token, sucursalActiva } = useAuth();
  const hoy = toIsoDate(new Date());

  const [desde, setDesde] = useState(hoy);
  const [hasta, setHasta] = useState(hoy);
  const [data, setData] = useState<DashboardResumen | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const fetchResumen = async (d = desde, h = hasta) => {
    if (!sucursalActiva) return;
    setLoading(true);
    setError('');
    try {
      const url = `/api/v1/reportes/resumen?sucursalId=${sucursalActiva.id}&desde=${d}&hasta=${h}`;
      const res = await fetch(url, {
        headers: { Authorization: `Bearer ${token}` },
      });
      if (!res.ok) throw new Error(`Error ${res.status} al cargar el dashboard`);
      const json: DashboardResumen = await res.json();
      setData(json);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al cargar reporte');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchResumen();
  }, [sucursalActiva?.id]);

  const aplicarRango = (tipo: 'hoy' | '7d' | 'mes') => {
    const now = new Date();
    const h = toIsoDate(now);
    let d = h;
    if (tipo === '7d') {
      const past = new Date(now);
      past.setDate(now.getDate() - 6);
      d = toIsoDate(past);
    } else if (tipo === 'mes') {
      d = toIsoDate(new Date(now.getFullYear(), now.getMonth(), 1));
    }
    setDesde(d);
    setHasta(h);
    fetchResumen(d, h);
  };

  const exportarCsv = () => {
    if (!data) return;
    const rows: string[] = [
      `Reporte de Ventas - ${sucursalActiva?.nombre || 'Sucursal'}`,
      `Periodo,${data.desde} a ${data.hasta}`,
      '',
      'Indicador,Valor',
      `Ventas Completadas,${data.cantidadVentas}`,
      `Total Vendido (Q),${Number(data.totalVentas).toFixed(2)}`,
      `Ticket Promedio (Q),${Number(data.ticketPromedio).toFixed(2)}`,
      `Costo Estimado (Q),${Number(data.costoEstimado).toFixed(2)}`,
      `Utilidad Estimada (Q),${Number(data.utilidadEstimada).toFixed(2)}`,
      `Margen (%),${Number(data.margenPorcentaje).toFixed(2)}%`,
      '',
      'Metodo de Pago,Transacciones,Total (Q)',
      ...data.porMetodoPago.map(
        (m) => `${m.metodo},${m.cantidad},${Number(m.total).toFixed(2)}`
      ),
      '',
      'Top Productos,Presentacion,Unidades,Total (Q)',
      ...data.topProductos.map(
        (p) =>
          `"${p.productoNombre}","${p.presentacionNombre}",${Number(p.unidadesVendidas).toFixed(2)},${Number(p.totalVendido).toFixed(2)}`
      ),
    ];

    const blob = new Blob(['\uFEFF' + rows.join('\n')], {
      type: 'text/csv;charset=utf-8;',
    });
    const link = document.createElement('a');
    link.href = URL.createObjectURL(blob);
    link.download = `reporte-contaria-${data.desde}-a-${data.hasta}.csv`;
    link.click();
    URL.revokeObjectURL(link.href);
  };

  const fmtQ = (n: number | undefined) =>
    `Q ${Number(n ?? 0).toLocaleString('es-GT', {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    })}`;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          flexWrap: 'wrap',
          gap: '0.75rem',
        }}
      >
        <h2 style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', margin: 0 }}>
          <BarChart3 size={22} />
          Dashboard y Reportes
        </h2>

        <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap', alignItems: 'center' }}>
          <button type="button" className="btn-secondary btn-sm" onClick={() => aplicarRango('hoy')}>
            Hoy
          </button>
          <button type="button" className="btn-secondary btn-sm" onClick={() => aplicarRango('7d')}>
            Últimos 7 días
          </button>
          <button type="button" className="btn-secondary btn-sm" onClick={() => aplicarRango('mes')}>
            Este mes
          </button>
          <input
            type="date"
            value={desde}
            onChange={(e) => setDesde(e.target.value)}
          />
          <input
            type="date"
            value={hasta}
            onChange={(e) => setHasta(e.target.value)}
          />
          <button
            type="button"
            className="btn-primary btn-sm"
            onClick={() => fetchResumen(desde, hasta)}
            disabled={loading}
          >
            <RefreshCw size={15} />
            Consultar
          </button>
          <button
            type="button"
            className="btn-secondary btn-sm"
            onClick={exportarCsv}
            disabled={!data}
          >
            <Download size={15} />
            Exportar CSV
          </button>
        </div>
      </div>

      {error && <div className="alert-error">{error}</div>}

      {loading && !data ? (
        <p>Cargando indicadores...</p>
      ) : (
        data && (
          <>
            <div
              style={{
                display: 'grid',
                gridTemplateColumns: 'repeat(auto-fit, minmax(210px, 1fr))',
                gap: '0.75rem',
              }}
            >
              <div className="card" style={{ padding: '1rem' }}>
                <small style={{ color: '#64748b' }}>Total Vendido</small>
                <div style={{ fontSize: '1.5rem', fontWeight: 700, marginTop: '0.25rem' }}>
                  {fmtQ(data.totalVentas)}
                </div>
                <small style={{ color: '#64748b' }}>
                  {data.cantidadVentas} ventas completadas
                </small>
              </div>

              <div className="card" style={{ padding: '1rem' }}>
                <small style={{ color: '#64748b' }}>Ticket Promedio</small>
                <div style={{ fontSize: '1.5rem', fontWeight: 700, marginTop: '0.25rem' }}>
                  {fmtQ(data.ticketPromedio)}
                </div>
                <small style={{ color: '#64748b' }}>Por transacción</small>
              </div>

              <div className="card" style={{ padding: '1rem' }}>
                <small style={{ color: '#64748b' }}>Costo Estimado (Kardex)</small>
                <div style={{ fontSize: '1.5rem', fontWeight: 700, marginTop: '0.25rem' }}>
                  {fmtQ(data.costoEstimado)}
                </div>
                <small style={{ color: '#64748b' }}>Costo histórico de salidas</small>
              </div>

              <div className="card" style={{ padding: '1rem' }}>
                <small style={{ color: '#64748b' }}>Utilidad Bruta Estimada</small>
                <div
                  style={{
                    fontSize: '1.5rem',
                    fontWeight: 700,
                    marginTop: '0.25rem',
                    color: '#0f766e',
                  }}
                >
                  {fmtQ(data.utilidadEstimada)}
                </div>
                <small style={{ color: '#0f766e' }}>
                  Margen: {Number(data.margenPorcentaje).toFixed(2)}%
                </small>
              </div>
            </div>

            <div
              style={{
                display: 'grid',
                gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))',
                gap: '1rem',
              }}
            >
              <div className="card" style={{ padding: '1rem', overflowX: 'auto' }}>
                <h3 style={{ marginTop: 0 }}>Desglose por Método de Pago</h3>
                <table className="data-table" style={{ width: '100%' }}>
                  <thead>
                    <tr>
                      <th>Método</th>
                      <th>Pagos</th>
                      <th>Total</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.porMetodoPago.length === 0 ? (
                      <tr>
                        <td colSpan={3} style={{ textAlign: 'center', padding: '1rem' }}>
                          Sin pagos en este período.
                        </td>
                      </tr>
                    ) : (
                      data.porMetodoPago.map((m) => (
                        <tr key={m.metodo}>
                          <td><strong>{m.metodo}</strong></td>
                          <td>{m.cantidad}</td>
                          <td>{fmtQ(m.total)}</td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>

              <div className="card" style={{ padding: '1rem', overflowX: 'auto' }}>
                <h3 style={{ marginTop: 0 }}>Top 5 Productos Más Vendidos</h3>
                <table className="data-table" style={{ width: '100%' }}>
                  <thead>
                    <tr>
                      <th>Producto</th>
                      <th>Presentación</th>
                      <th>Unidades</th>
                      <th>Total</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.topProductos.length === 0 ? (
                      <tr>
                        <td colSpan={4} style={{ textAlign: 'center', padding: '1rem' }}>
                          Sin ventas en este período.
                        </td>
                      </tr>
                    ) : (
                      data.topProductos.map((p, idx) => (
                        <tr key={`${p.productoNombre}-${p.presentacionNombre}-${idx}`}>
                          <td><strong>{p.productoNombre}</strong></td>
                          <td>{p.presentacionNombre}</td>
                          <td>{Number(p.unidadesVendidas).toFixed(2)}</td>
                          <td>{fmtQ(p.totalVendido)}</td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          </>
        )
      )}
    </div>
  );
}
