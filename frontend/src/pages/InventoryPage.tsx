import { useEffect, useState, type FormEvent } from 'react';
import {
  AlertTriangle,
  ArrowDownUp,
  History,
  Package,
  RefreshCw,
  Search,
  SlidersHorizontal,
} from 'lucide-react';
import { apiFetch } from '../api/client';
import { useAuth } from '../context/AuthContext';

interface SaldoItem {
  sucursalId: number;
  productoId: number;
  sku: string;
  productoNombre: string;
  unidadBaseAbreviatura: string;
  stockActual: number;
  stockMinimo: number;
  costoPromedio: number;
  bajoMinimo: boolean;
}

interface KardexItem {
  id: number;
  tipo: string;
  cantidadBase: number;
  stockAnterior: number;
  stockResultante: number;
  costoUnitario: number;
  referenciaTipo: string | null;
  referenciaId: number | null;
  observacion: string | null;
  usuario: string;
  creadoEn: string;
}

export function InventoryPage() {
  const { usuario, sucursalActiva } = useAuth();
  const sucursalId = sucursalActiva?.id ?? 1;

  const puedeAjustar = ['ADMIN', 'SUPERVISOR', 'BODEGUERO'].includes(
    usuario?.rol ?? ''
  );

  const [saldos, setSaldos] = useState<SaldoItem[]>([]);
  const [cargando, setCargando] = useState(true);
  const [soloBajoMinimo, setSoloBajoMinimo] = useState(false);
  const [filtro, setFiltro] = useState('');
  const [error, setError] = useState<string | null>(null);

  // Modal Kardex
  const [kardexProd, setKardexProd] = useState<SaldoItem | null>(null);
  const [kardexItems, setKardexItems] = useState<KardexItem[]>([]);
  const [cargandoKardex, setCargandoKardex] = useState(false);

  // Modal Ajuste
  const [ajusteProd, setAjusteProd] = useState<SaldoItem | null>(null);
  const [tipoAjuste, setTipoAjuste] = useState<'AJUSTE_ENTRADA' | 'AJUSTE_SALIDA'>(
    'AJUSTE_ENTRADA'
  );
  const [cantidadAjuste, setCantidadAjuste] = useState('');
  const [costoAjuste, setCostoAjuste] = useState('');
  const [obsAjuste, setObsAjuste] = useState('');
  const [guardandoAjuste, setGuardandoAjuste] = useState(false);

  const cargarSaldos = async () => {
    setCargando(true);
    setError(null);
    try {
      const data = await apiFetch<SaldoItem[]>(
        `/api/v1/inventory/saldos?sucursalId=${sucursalId}&soloBajoMinimo=${soloBajoMinimo}`
      );
      setSaldos(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al cargar inventario');
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => {
    cargarSaldos();
  }, [sucursalId, soloBajoMinimo]);

  const abrirKardex = async (item: SaldoItem) => {
    setKardexProd(item);
    setKardexItems([]);
    setCargandoKardex(true);
    try {
      const data = await apiFetch<KardexItem[]>(
        `/api/v1/inventory/kardex?sucursalId=${sucursalId}&productoId=${item.productoId}`
      );
      setKardexItems(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al cargar Kardex');
    } finally {
      setCargandoKardex(false);
    }
  };

  const abrirAjuste = (item: SaldoItem) => {
    setAjusteProd(item);
    setTipoAjuste('AJUSTE_ENTRADA');
    setCantidadAjuste('');
    setCostoAjuste(String(item.costoPromedio ?? 0));
    setObsAjuste('');
    setError(null);
  };

  const handleGuardarAjuste = async (e: FormEvent) => {
    e.preventDefault();
    if (!ajusteProd) return;
    setGuardandoAjuste(true);
    setError(null);
    try {
      await apiFetch('/api/v1/inventory/ajustes', {
        method: 'POST',
        body: JSON.stringify({
          sucursalId,
          productoId: ajusteProd.productoId,
          tipo: tipoAjuste,
          cantidadBase: Number(cantidadAjuste),
          costoUnitario: tipoAjuste === 'AJUSTE_ENTRADA' ? Number(costoAjuste) || 0 : 0,
          observacion: obsAjuste.trim() || 'Ajuste manual desde web',
        }),
      });
      setAjusteProd(null);
      await cargarSaldos();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo registrar el ajuste');
    } finally {
      setGuardandoAjuste(false);
    }
  };

  const filtrados = saldos.filter((s) => {
    const q = filtro.trim().toLowerCase();
    if (!q) return true;
    return (
      s.productoNombre.toLowerCase().includes(q) ||
      s.sku.toLowerCase().includes(q)
    );
  });

  const totalAlertas = saldos.filter((s) => s.bajoMinimo).length;
  const valorTotal = saldos.reduce(
    (acc, s) => acc + Number(s.stockActual) * Number(s.costoPromedio),
    0
  );

  return (
    <div className="pos-container">
      {/* Tarjetas resumen */}
      <div className="kpi-grid">
        <div className="card kpi-card">
          <span className="muted-text">Productos en Sucursal</span>
          <strong>{saldos.length}</strong>
        </div>
        <div className="card kpi-card">
          <span className="muted-text">Bajo Stock Mínimo</span>
          <strong className={totalAlertas > 0 ? 'text-danger' : ''}>
            {totalAlertas}
          </strong>
        </div>
        <div className="card kpi-card">
          <span className="muted-text">Valor Estimado (Costo Prom.)</span>
          <strong>Q{valorTotal.toFixed(2)}</strong>
        </div>
      </div>

      {error && <div className="alert-error">{error}</div>}

      {/* Barra de filtros */}
      <div className="card">
        <div className="toolbar">
          <div className="input-icon" style={{ flex: 1, minWidth: 220 }}>
            <Search size={18} />
            <input
              type="text"
              value={filtro}
              onChange={(e) => setFiltro(e.target.value)}
              placeholder="Filtrar por SKU o nombre de producto..."
            />
          </div>

          <label className="checkbox-pill">
            <input
              type="checkbox"
              checked={soloBajoMinimo}
              onChange={(e) => setSoloBajoMinimo(e.target.checked)}
            />
            <AlertTriangle size={15} />
            Solo bajo mínimo
          </label>

          <button
            type="button"
            className="btn-secondary btn-sm"
            onClick={cargarSaldos}
            disabled={cargando}
          >
            <RefreshCw size={15} />
            Actualizar
          </button>
        </div>

        {/* Tabla de saldos */}
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>SKU</th>
                <th>Producto</th>
                <th className="num">Stock Actual</th>
                <th className="num">Mínimo</th>
                <th className="num">Costo Prom.</th>
                <th>Estado</th>
                <th className="num">Acciones</th>
              </tr>
            </thead>
            <tbody>
              {cargando ? (
                <tr>
                  <td colSpan={7} className="empty-cell">
                    Cargando inventario...
                  </td>
                </tr>
              ) : filtrados.length === 0 ? (
                <tr>
                  <td colSpan={7} className="empty-cell">
                    No hay productos que coincidan con el filtro.
                  </td>
                </tr>
              ) : (
                filtrados.map((item) => (
                  <tr key={item.productoId}>
                    <td>
                      <code>{item.sku}</code>
                    </td>
                    <td>
                      <div className="cell-title">
                        <Package size={15} />
                        <strong>{item.productoNombre}</strong>
                      </div>
                    </td>
                    <td className="num">
                      <strong>
                        {Number(item.stockActual).toFixed(2)}{' '}
                        {item.unidadBaseAbreviatura}
                      </strong>
                    </td>
                    <td className="num muted-text">
                      {Number(item.stockMinimo).toFixed(2)}
                    </td>
                    <td className="num">
                      Q{Number(item.costoPromedio).toFixed(4)}
                    </td>
                    <td>
                      {item.bajoMinimo ? (
                        <span className="badge-warn">BAJO MÍNIMO</span>
                      ) : (
                        <span className="badge-open">OK</span>
                      )}
                    </td>
                    <td className="num">
                      <div className="row-actions">
                        <button
                          type="button"
                          className="btn-secondary btn-sm"
                          onClick={() => abrirKardex(item)}
                        >
                          <History size={14} />
                          Kardex
                        </button>
                        {puedeAjustar && (
                          <button
                            type="button"
                            className="btn-primary btn-sm"
                            onClick={() => abrirAjuste(item)}
                          >
                            <SlidersHorizontal size={14} />
                            Ajustar
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Modal Kardex */}
      {kardexProd && (
        <div className="modal-backdrop">
          <div className="modal-card modal-wide">
            <div className="card-title">
              <ArrowDownUp size={20} />
              <h3>
                Kardex — {kardexProd.productoNombre} ({kardexProd.sku})
              </h3>
            </div>

            <div className="table-wrap" style={{ maxHeight: '55vh', overflowY: 'auto' }}>
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Fecha</th>
                    <th>Tipo</th>
                    <th className="num">Cantidad</th>
                    <th className="num">Anterior</th>
                    <th className="num">Resultante</th>
                    <th className="num">Costo</th>
                    <th>Usuario / Obs.</th>
                  </tr>
                </thead>
                <tbody>
                  {cargandoKardex ? (
                    <tr>
                      <td colSpan={7} className="empty-cell">
                        Cargando movimientos...
                      </td>
                    </tr>
                  ) : kardexItems.length === 0 ? (
                    <tr>
                      <td colSpan={7} className="empty-cell">
                        Sin movimientos registrados.
                      </td>
                    </tr>
                  ) : (
                    kardexItems.map((m) => (
                      <tr key={m.id}>
                        <td className="muted-text">
                          {new Date(m.creadoEn).toLocaleString('es-GT')}
                        </td>
                        <td>
                          <span
                            className={
                              m.tipo.includes('ENTRADA') ||
                              m.tipo === 'COMPRA' ||
                              m.tipo === 'ANULACION_VENTA'
                                ? 'badge-open'
                                : 'badge-warn'
                            }
                          >
                            {m.tipo}
                          </span>
                        </td>
                        <td className="num">
                          <strong>{Number(m.cantidadBase).toFixed(2)}</strong>
                        </td>
                        <td className="num muted-text">
                          {Number(m.stockAnterior).toFixed(2)}
                        </td>
                        <td className="num">
                          <strong>{Number(m.stockResultante).toFixed(2)}</strong>
                        </td>
                        <td className="num">Q{Number(m.costoUnitario).toFixed(2)}</td>
                        <td>
                          <div>{m.observacion || '—'}</div>
                          <small className="muted-text">por {m.usuario}</small>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>

            <div className="modal-actions">
              <button
                type="button"
                className="btn-primary"
                onClick={() => setKardexProd(null)}
              >
                Cerrar
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Modal Ajuste */}
      {ajusteProd && (
        <div className="modal-backdrop">
          <div className="modal-card">
            <h3>Ajustar Stock — {ajusteProd.productoNombre}</h3>
            <p className="muted-text" style={{ marginBottom: '1rem' }}>
              Stock actual: <strong>{Number(ajusteProd.stockActual).toFixed(2)}</strong>{' '}
              {ajusteProd.unidadBaseAbreviatura}
            </p>
            <form onSubmit={handleGuardarAjuste} className="stack">
              <label className="field">
                <span>Tipo de movimiento</span>
                <select
                  className="input-plain"
                  value={tipoAjuste}
                  onChange={(e) =>
                    setTipoAjuste(
                      e.target.value as 'AJUSTE_ENTRADA' | 'AJUSTE_SALIDA'
                    )
                  }
                >
                  <option value="AJUSTE_ENTRADA">Entrada (sumar stock)</option>
                  <option value="AJUSTE_SALIDA">Salida (restar stock)</option>
                </select>
              </label>

              <label className="field">
                <span>Cantidad ({ajusteProd.unidadBaseAbreviatura})</span>
                <input
                  type="number"
                  step="0.01"
                  min="0.01"
                  className="input-plain"
                  value={cantidadAjuste}
                  onChange={(e) => setCantidadAjuste(e.target.value)}
                  required
                  autoFocus
                />
              </label>

              {tipoAjuste === 'AJUSTE_ENTRADA' && (
                <label className="field">
                  <span>Costo unitario (Q)</span>
                  <input
                    type="number"
                    step="0.0001"
                    min="0"
                    className="input-plain"
                    value={costoAjuste}
                    onChange={(e) => setCostoAjuste(e.target.value)}
                  />
                </label>
              )}

              <label className="field">
                <span>Motivo / Observación</span>
                <input
                  type="text"
                  className="input-plain"
                  value={obsAjuste}
                  onChange={(e) => setObsAjuste(e.target.value)}
                  placeholder="Ej. Conteo físico, merma, reposición"
                  required
                />
              </label>

              <div className="modal-actions">
                <button
                  type="button"
                  className="btn-secondary"
                  onClick={() => setAjusteProd(null)}
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  className="btn-primary"
                  disabled={guardandoAjuste}
                >
                  {guardandoAjuste ? 'Guardando...' : 'Registrar Ajuste'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
