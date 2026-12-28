import { useEffect, useState, type FormEvent } from 'react';
import {
  Ban,
  Eye,
  Plus,
  RefreshCw,
  Search,
  ShoppingBag,
  Trash2,
  UserPlus,
} from 'lucide-react';
import { apiFetch } from '../api/client';
import { useAuth } from '../context/AuthContext';

interface Proveedor {
  id: number;
  nit: string;
  nombre: string;
  telefono?: string | null;
}

interface CompraDetalle {
  id: number;
  productoId: number;
  sku: string;
  productoNombre: string;
  presentacionId: number;
  presentacionNombre: string;
  cantidadPresentacion: number;
  cantidadBase: number;
  costoUnitarioPresentacion: number;
  subtotal: number;
}

interface Compra {
  id: number;
  sucursalId: number;
  proveedorId: number;
  proveedorNombre: string;
  usuario: string;
  numeroDocumento: string;
  fechaCompra?: string;
  creadoEn?: string;
  total: number;
  estado: string;
  observacion?: string | null;
  detalles: CompraDetalle[];
}

interface ProductoBuscado {
  presentacionId: number;
  sku: string;
  productoNombre: string;
  presentacionNombre: string;
}

interface LineaNuevaCompra extends ProductoBuscado {
  cantidadPresentacion: number;
  costoUnitarioPresentacion: number;
}

export function PurchasesPage() {
  const { usuario, sucursalActiva } = useAuth();
  const sucursalId = sucursalActiva?.id ?? 1;
  const puedeAnular = ['ADMIN', 'SUPERVISOR'].includes(usuario?.rol ?? '');

  const [compras, setCompras] = useState<Compra[]>([]);
  const [proveedores, setProveedores] = useState<Proveedor[]>([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Modal Detalle
  const [detalleCompra, setDetalleCompra] = useState<Compra | null>(null);
  const [anulando, setAnulando] = useState(false);

  // Modal Nueva Compra
  const [mostrarNueva, setMostrarNueva] = useState(false);
  const [proveedorId, setProveedorId] = useState<number>(0);
  const [numeroDocumento, setNumeroDocumento] = useState('');
  const [observacion, setObservacion] = useState('');
  const [queryProd, setQueryProd] = useState('');
  const [resultadosProd, setResultadosProd] = useState<ProductoBuscado[]>([]);
  const [lineas, setLineas] = useState<LineaNuevaCompra[]>([]);
  const [guardando, setGuardando] = useState(false);

  // Mini formulario de proveedor rápido
  const [mostrarNuevoProv, setMostrarNuevoProv] = useState(false);
  const [provNit, setProvNit] = useState('');
  const [provNombre, setProvNombre] = useState('');
  const [provTel, setProvTel] = useState('');

  const cargarDatos = async () => {
    setCargando(true);
    setError(null);
    try {
      const [comprasData, provData] = await Promise.all([
        apiFetch<Compra[]>(`/api/v1/purchases?sucursalId=${sucursalId}`),
        apiFetch<Proveedor[]>('/api/v1/parties/proveedores'),
      ]);
      setCompras(comprasData);
      setProveedores(provData);
      if (provData.length > 0 && proveedorId === 0) {
        setProveedorId(provData[0].id);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al cargar compras');
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => {
    cargarDatos();
  }, [sucursalId]);

  const handleBuscarProducto = async (e: FormEvent) => {
    e.preventDefault();
    if (!queryProd.trim()) return;
    setError(null);
    try {
      const raw = await apiFetch<Record<string, unknown>[]>(
        `/api/v1/catalog/pos/buscar?q=${encodeURIComponent(queryProd.trim())}`
      );
      const normalizados: ProductoBuscado[] = raw.map((item) => ({
        presentacionId: Number(item.presentacionId ?? item.id),
        sku: String(item.sku ?? ''),
        productoNombre: String(item.productoNombre ?? item.nombre ?? 'Producto'),
        presentacionNombre: String(
          item.presentacionNombre ?? item.presentacion ?? 'Unidad'
        ),
      }));
      setResultadosProd(normalizados);
      if (normalizados.length === 1) {
        agregarLinea(normalizados[0]);
        setQueryProd('');
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al buscar productos');
    }
  };

  const agregarLinea = (prod: ProductoBuscado) => {
    setLineas((prev) => {
      if (prev.some((l) => l.presentacionId === prod.presentacionId)) {
        return prev;
      }
      return [
        ...prev,
        { ...prod, cantidadPresentacion: 1, costoUnitarioPresentacion: 0 },
      ];
    });
  };

  const actualizarLinea = (
    presentacionId: number,
    campo: 'cantidadPresentacion' | 'costoUnitarioPresentacion',
    valor: number
  ) => {
    setLineas((prev) =>
      prev.map((l) =>
        l.presentacionId === presentacionId ? { ...l, [campo]: valor } : l
      )
    );
  };

  const eliminarLinea = (presentacionId: number) => {
    setLineas((prev) => prev.filter((l) => l.presentacionId !== presentacionId));
  };

  const totalNueva = lineas.reduce(
    (acc, l) => acc + l.cantidadPresentacion * l.costoUnitarioPresentacion,
    0
  );

  const handleCrearProveedor = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    try {
      const nuevo = await apiFetch<Proveedor>('/api/v1/parties/proveedores', {
        method: 'POST',
        body: JSON.stringify({
          nit: provNit.trim() || 'CF',
          nombre: provNombre.trim(),
          telefono: provTel.trim() || null,
        }),
      });
      setProveedores((prev) => [...prev, nuevo]);
      setProveedorId(nuevo.id);
      setProvNit('');
      setProvNombre('');
      setProvTel('');
      setMostrarNuevoProv(false);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo crear el proveedor');
    }
  };

  const handleRegistrarCompra = async (e: FormEvent) => {
    e.preventDefault();
    if (!proveedorId || lineas.length === 0) {
      setError('Selecciona un proveedor y agrega al menos un producto.');
      return;
    }
    setGuardando(true);
    setError(null);
    try {
      await apiFetch('/api/v1/purchases', {
        method: 'POST',
        body: JSON.stringify({
          sucursalId,
          proveedorId,
          numeroDocumento: numeroDocumento.trim(),
          observacion: observacion.trim() || null,
          detalles: lineas.map((l) => ({
            presentacionId: l.presentacionId,
            cantidadPresentacion: l.cantidadPresentacion,
            costoUnitarioPresentacion: l.costoUnitarioPresentacion,
          })),
        }),
      });
      setMostrarNueva(false);
      setNumeroDocumento('');
      setObservacion('');
      setLineas([]);
      setResultadosProd([]);
      await cargarDatos();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al registrar la compra');
    } finally {
      setGuardando(false);
    }
  };

  const handleAnular = async (compraId: number) => {
    if (!window.confirm('¿Seguro que deseas anular esta compra y revertir el stock?')) {
      return;
    }
    setAnulando(true);
    setError(null);
    try {
      const actualizada = await apiFetch<Compra>(
        `/api/v1/purchases/${compraId}/anular`,
        { method: 'POST' }
      );
      setDetalleCompra(actualizada);
      await cargarDatos();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo anular la compra');
    } finally {
      setAnulando(false);
    }
  };

  const completadas = compras.filter((c) => c.estado === 'COMPLETADA');
  const totalInvertido = completadas.reduce((acc, c) => acc + Number(c.total), 0);

  return (
    <div className="pos-container">
      {/* KPIs */}
      <div className="kpi-grid">
        <div className="card kpi-card">
          <span className="muted-text">Compras Registradas</span>
          <strong>{compras.length}</strong>
        </div>
        <div className="card kpi-card">
          <span className="muted-text">Compras Completadas</span>
          <strong>{completadas.length}</strong>
        </div>
        <div className="card kpi-card">
          <span className="muted-text">Total Compras (Sucursal)</span>
          <strong>Q{totalInvertido.toFixed(2)}</strong>
        </div>
      </div>

      {error && <div className="alert-error">{error}</div>}

      {/* Tabla historial */}
      <div className="card">
        <div className="toolbar" style={{ justifyContent: 'space-between' }}>
          <div className="card-title" style={{ marginBottom: 0 }}>
            <ShoppingBag size={20} />
            <h3>Historial de Compras</h3>
          </div>
          <div className="row-actions">
            <button
              type="button"
              className="btn-secondary btn-sm"
              onClick={cargarDatos}
              disabled={cargando}
            >
              <RefreshCw size={15} />
              Actualizar
            </button>
            <button
              type="button"
              className="btn-primary btn-sm"
              onClick={() => {
                setError(null);
                setMostrarNueva(true);
              }}
            >
              <Plus size={15} />
              Nueva Compra
            </button>
          </div>
        </div>

        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Fecha</th>
                <th>Documento</th>
                <th>Proveedor</th>
                <th>Usuario</th>
                <th className="num">Total</th>
                <th>Estado</th>
                <th className="num">Acciones</th>
              </tr>
            </thead>
            <tbody>
              {cargando ? (
                <tr>
                  <td colSpan={7} className="empty-cell">
                    Cargando compras...
                  </td>
                </tr>
              ) : compras.length === 0 ? (
                <tr>
                  <td colSpan={7} className="empty-cell">
                    Aún no hay compras registradas en esta sucursal.
                  </td>
                </tr>
              ) : (
                compras.map((c) => (
                  <tr key={c.id}>
                    <td className="muted-text">
                      {new Date(c.fechaCompra || c.creadoEn || '').toLocaleString(
                        'es-GT'
                      )}
                    </td>
                    <td>
                      <code>{c.numeroDocumento}</code>
                    </td>
                    <td>
                      <strong>{c.proveedorNombre}</strong>
                    </td>
                    <td className="muted-text">{c.usuario}</td>
                    <td className="num">
                      <strong>Q{Number(c.total).toFixed(2)}</strong>
                    </td>
                    <td>
                      {c.estado === 'COMPLETADA' ? (
                        <span className="badge-open">COMPLETADA</span>
                      ) : (
                        <span className="badge-warn">ANULADA</span>
                      )}
                    </td>
                    <td className="num">
                      <button
                        type="button"
                        className="btn-secondary btn-sm"
                        onClick={() => setDetalleCompra(c)}
                      >
                        <Eye size={14} />
                        Ver detalle
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Modal Detalle de Compra */}
      {detalleCompra && (
        <div className="modal-backdrop">
          <div className="modal-card modal-wide">
            <div
              className="toolbar"
              style={{ justifyContent: 'space-between', marginBottom: '0.75rem' }}
            >
              <div>
                <h3>Compra {detalleCompra.numeroDocumento}</h3>
                <p className="muted-text">
                  Proveedor: <strong>{detalleCompra.proveedorNombre}</strong> · Estado:{' '}
                  <strong>{detalleCompra.estado}</strong>
                </p>
              </div>
              {puedeAnular && detalleCompra.estado === 'COMPLETADA' && (
                <button
                  type="button"
                  className="btn-danger btn-sm"
                  onClick={() => handleAnular(detalleCompra.id)}
                  disabled={anulando}
                >
                  <Ban size={15} />
                  {anulando ? 'Anulando...' : 'Anular Compra'}
                </button>
              )}
            </div>

            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>SKU</th>
                    <th>Producto</th>
                    <th>Presentación</th>
                    <th className="num">Cant. Pres.</th>
                    <th className="num">Cant. Base</th>
                    <th className="num">Costo Unit.</th>
                    <th className="num">Subtotal</th>
                  </tr>
                </thead>
                <tbody>
                  {detalleCompra.detalles.map((d) => (
                    <tr key={d.id}>
                      <td>
                        <code>{d.sku}</code>
                      </td>
                      <td>{d.productoNombre}</td>
                      <td className="muted-text">{d.presentacionNombre}</td>
                      <td className="num">{Number(d.cantidadPresentacion).toFixed(2)}</td>
                      <td className="num muted-text">
                        {Number(d.cantidadBase).toFixed(2)}
                      </td>
                      <td className="num">
                        Q{Number(d.costoUnitarioPresentacion).toFixed(2)}
                      </td>
                      <td className="num">
                        <strong>Q{Number(d.subtotal).toFixed(2)}</strong>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div
              className="totals-box"
              style={{ marginTop: '1rem', flexDirection: 'row', justifyContent: 'space-between' }}
            >
              <span className="muted-text">
                {detalleCompra.observacion || 'Sin observaciones'}
              </span>
              <strong>Total: Q{Number(detalleCompra.total).toFixed(2)}</strong>
            </div>

            <div className="modal-actions">
              <button
                type="button"
                className="btn-primary"
                onClick={() => setDetalleCompra(null)}
              >
                Cerrar
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Modal Nueva Compra */}
      {mostrarNueva && (
        <div className="modal-backdrop">
          <div className="modal-card modal-wide" style={{ maxHeight: '90vh', overflowY: 'auto' }}>
            <h3 style={{ marginBottom: '0.85rem' }}>Registrar Nueva Compra</h3>

            {/* Cabecera de compra */}
            <div className="row-2" style={{ marginBottom: '0.75rem' }}>
              <label className="field">
                <span>Proveedor</span>
                <div style={{ display: 'flex', gap: '0.4rem' }}>
                  <select
                    className="input-plain"
                    value={proveedorId}
                    onChange={(e) => setProveedorId(Number(e.target.value))}
                  >
                    {proveedores.map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.nit} — {p.nombre}
                      </option>
                    ))}
                  </select>
                  <button
                    type="button"
                    className="btn-secondary btn-sm"
                    title="Nuevo proveedor"
                    onClick={() => setMostrarNuevoProv((v) => !v)}
                  >
                    <UserPlus size={15} />
                  </button>
                </div>
              </label>

              <label className="field">
                <span>No. Documento / Factura</span>
                <input
                  type="text"
                  className="input-plain"
                  value={numeroDocumento}
                  onChange={(e) => setNumeroDocumento(e.target.value)}
                  placeholder="Ej. FAC-B-2040"
                  required
                />
              </label>
            </div>

            {/* Mini formulario de proveedor rápido */}
            {mostrarNuevoProv && (
              <form
                onSubmit={handleCrearProveedor}
                className="card"
                style={{ marginBottom: '0.85rem', background: '#f8fafc' }}
              >
                <strong style={{ display: 'block', marginBottom: '0.5rem' }}>
                  Crear Proveedor Rápido
                </strong>
                <div className="row-2" style={{ marginBottom: '0.5rem' }}>
                  <input
                    type="text"
                    className="input-plain"
                    placeholder="NIT (ej. 123456-7)"
                    value={provNit}
                    onChange={(e) => setProvNit(e.target.value)}
                    required
                  />
                  <input
                    type="text"
                    className="input-plain"
                    placeholder="Nombre comercial"
                    value={provNombre}
                    onChange={(e) => setProvNombre(e.target.value)}
                    required
                  />
                </div>
                <div style={{ display: 'flex', gap: '0.5rem' }}>
                  <input
                    type="text"
                    className="input-plain"
                    placeholder="Teléfono (opcional)"
                    value={provTel}
                    onChange={(e) => setProvTel(e.target.value)}
                  />
                  <button type="submit" className="btn-primary btn-sm">
                    Guardar
                  </button>
                </div>
              </form>
            )}

            {/* Buscador de productos */}
            <form onSubmit={handleBuscarProducto} className="search-bar">
              <div className="input-icon" style={{ flex: 1 }}>
                <Search size={18} />
                <input
                  type="text"
                  value={queryProd}
                  onChange={(e) => setQueryProd(e.target.value)}
                  placeholder="Buscar producto por nombre, SKU o código de barras..."
                />
              </div>
              <button type="submit" className="btn-secondary">
                Buscar
              </button>
            </form>

            {resultadosProd.length > 0 && (
              <div
                style={{
                  display: 'flex',
                  gap: '0.5rem',
                  flexWrap: 'wrap',
                  marginBottom: '0.85rem',
                }}
              >
                {resultadosProd.map((p) => (
                  <button
                    key={p.presentacionId}
                    type="button"
                    className="btn-secondary btn-sm"
                    onClick={() => agregarLinea(p)}
                  >
                    + {p.productoNombre} ({p.presentacionNombre})
                  </button>
                ))}
              </div>
            )}

            {/* Líneas de compra */}
            <form onSubmit={handleRegistrarCompra} className="stack">
              <div className="table-wrap">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Producto / Presentación</th>
                      <th className="num">Cantidad</th>
                      <th className="num">Costo Unit. (Q)</th>
                      <th className="num">Subtotal</th>
                      <th></th>
                    </tr>
                  </thead>
                  <tbody>
                    {lineas.length === 0 ? (
                      <tr>
                        <td colSpan={5} className="empty-cell">
                          Busca y agrega productos a la compra.
                        </td>
                      </tr>
                    ) : (
                      lineas.map((l) => (
                        <tr key={l.presentacionId}>
                          <td>
                            <strong>{l.productoNombre}</strong>
                            <div className="muted-text">{l.presentacionNombre}</div>
                          </td>
                          <td className="num">
                            <input
                              type="number"
                              step="0.01"
                              min="0.01"
                              className="input-plain"
                              style={{ width: 90, textAlign: 'right' }}
                              value={l.cantidadPresentacion}
                              onChange={(e) =>
                                actualizarLinea(
                                  l.presentacionId,
                                  'cantidadPresentacion',
                                  Number(e.target.value)
                                )
                              }
                              required
                            />
                          </td>
                          <td className="num">
                            <input
                              type="number"
                              step="0.01"
                              min="0.01"
                              className="input-plain"
                              style={{ width: 100, textAlign: 'right' }}
                              value={l.costoUnitarioPresentacion}
                              onChange={(e) =>
                                actualizarLinea(
                                  l.presentacionId,
                                  'costoUnitarioPresentacion',
                                  Number(e.target.value)
                                )
                              }
                              required
                            />
                          </td>
                          <td className="num">
                            <strong>
                              Q
                              {(
                                l.cantidadPresentacion * l.costoUnitarioPresentacion
                              ).toFixed(2)}
                            </strong>
                          </td>
                          <td className="num">
                            <button
                              type="button"
                              className="icon-btn danger"
                              onClick={() => eliminarLinea(l.presentacionId)}
                            >
                              <Trash2 size={14} />
                            </button>
                          </td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>

              <label className="field">
                <span>Observaciones</span>
                <input
                  type="text"
                  className="input-plain"
                  value={observacion}
                  onChange={(e) => setObservacion(e.target.value)}
                  placeholder="Opcional"
                />
              </label>

              <div className="totals-box">
                <div className="total-line">
                  <span>TOTAL COMPRA</span>
                  <strong>Q{totalNueva.toFixed(2)}</strong>
                </div>
              </div>

              <div className="modal-actions">
                <button
                  type="button"
                  className="btn-secondary"
                  onClick={() => setMostrarNueva(false)}
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  className="btn-primary"
                  disabled={guardando || lineas.length === 0 || !numeroDocumento.trim()}
                >
                  {guardando ? 'Registrando...' : 'Registrar Compra'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
