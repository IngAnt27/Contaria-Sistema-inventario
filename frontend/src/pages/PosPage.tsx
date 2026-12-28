import { useEffect, useState, type FormEvent } from 'react';
import {
  CheckCircle2,
  Lock,
  Minus,
  Plus,
  Printer,
  Search,
  ShoppingBag,
  Trash2,
  Unlock,
} from 'lucide-react';
import { apiFetch } from '../api/client';
import { useAuth } from '../context/AuthContext';

interface Caja {
  id: number;
  sucursalId: number;
  nombre: string;
}

interface Turno {
  id: number;
  cajaId: number;
  cajaNombre: string;
  sucursalId: number;
  usuario: string;
  fechaApertura: string;
  montoApertura: number;
  montoCierreEsperado: number | null;
  montoCierreDeclarado: number | null;
  diferencia: number | null;
  estado: string;
}

interface Cliente {
  id: number;
  nit: string;
  nombre: string;
}

interface ProductoPos {
  presentacionId: number;
  sku: string;
  productoNombre: string;
  presentacionNombre: string;
  precio: number;
}

interface CartItem extends ProductoPos {
  cantidad: number;
}

interface VentaResponse {
  id: number;
  numeroComprobante: string;
  clienteNit: string;
  clienteNombre: string;
  fechaVenta: string;
  subtotalGravado: number;
  impuesto: number;
  total: number;
  vuelto: number;
  detalles: {
    id: number;
    productoNombre: string;
    presentacionNombre: string;
    cantidadPresentacion: number;
    precioUnitario: number;
    subtotal: number;
  }[];
  pagos: {
    id: number;
    metodo: string;
    monto: number;
  }[];
}

export function PosPage() {
  const { sucursalActiva } = useAuth();
  const sucursalId = sucursalActiva?.id ?? 1;

  const [cajas, setCajas] = useState<Caja[]>([]);
  const [cajaId, setCajaId] = useState<number>(1);
  const [turno, setTurno] = useState<Turno | null>(null);
  const [cargandoTurno, setCargandoTurno] = useState(true);

  const [montoApertura, setMontoApertura] = useState('500.00');
  const [clientes, setClientes] = useState<Cliente[]>([]);
  const [clienteId, setClienteId] = useState<number>(1);

  const [query, setQuery] = useState('');
  const [resultados, setResultados] = useState<ProductoPos[]>([]);
  const [carrito, setCarrito] = useState<CartItem[]>([]);

  const [metodoPago, setMetodoPago] = useState<'EFECTIVO' | 'TARJETA' | 'TRANSFERENCIA'>('EFECTIVO');
  const [montoRecibido, setMontoRecibido] = useState('');
  const [referenciaPago, setReferenciaPago] = useState('');

  const [error, setError] = useState<string | null>(null);
  const [procesando, setProcesando] = useState(false);

  const [ticket, setTicket] = useState<VentaResponse | null>(null);
  const [mostrarCierre, setMostrarCierre] = useState(false);
  const [montoDeclarado, setMontoDeclarado] = useState('');
  const [obsCierre, setObsCierre] = useState('');
  const [resumenCierre, setResumenCierre] = useState<Turno | null>(null);

  // Cargar cajas y clientes de la sucursal
  useEffect(() => {
    const cargarInicial = async () => {
      try {
        const [cajasData, clientesData] = await Promise.all([
          apiFetch<Caja[]>(`/api/v1/cash/cajas?sucursalId=${sucursalId}`),
          apiFetch<Cliente[]>('/api/v1/parties/clientes'),
        ]);
        setCajas(cajasData);
        if (cajasData.length > 0) setCajaId(cajasData[0].id);
        setClientes(clientesData);
        if (clientesData.length > 0) setClienteId(clientesData[0].id);
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Error cargando datos iniciales');
      }
    };
    cargarInicial();
  }, [sucursalId]);

  // Verificar turno activo de la caja seleccionada
  useEffect(() => {
    const verificarTurno = async () => {
      setCargandoTurno(true);
      setError(null);
      try {
        const t = await apiFetch<Turno>(`/api/v1/cash/turnos/activo?cajaId=${cajaId}`);
        setTurno(t);
      } catch {
        setTurno(null);
      } finally {
        setCargandoTurno(false);
      }
    };
    if (cajaId) verificarTurno();
  }, [cajaId]);

  const handleAbrirTurno = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setProcesando(true);
    try {
      const nuevo = await apiFetch<Turno>('/api/v1/cash/turnos/abrir', {
        method: 'POST',
        body: JSON.stringify({
          cajaId,
          montoApertura: Number(montoApertura) || 0,
        }),
      });
      setTurno(nuevo);
      setResumenCierre(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo abrir el turno');
    } finally {
      setProcesando(false);
    }
  };

  const handleBuscar = async (e: FormEvent) => {
    e.preventDefault();
    if (!query.trim()) return;
    setError(null);
    try {
      const raw = await apiFetch<Record<string, unknown>[]>(
        `/api/v1/catalog/pos/buscar?q=${encodeURIComponent(query.trim())}`
      );
      const normalizados: ProductoPos[] = raw.map((item) => ({
        presentacionId: Number(item.presentacionId ?? item.id),
        sku: String(item.sku ?? ''),
        productoNombre: String(item.productoNombre ?? item.nombre ?? 'Producto'),
        presentacionNombre: String(item.presentacionNombre ?? item.presentacion ?? 'Unidad'),
        precio: Number(item.precioFinal ?? item.precio ?? 0),
      }));
      setResultados(normalizados);
      if (normalizados.length === 1) {
        agregarAlCarrito(normalizados[0]);
        setQuery('');
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al buscar productos');
    }
  };

  const agregarAlCarrito = (prod: ProductoPos) => {
    setCarrito((prev) => {
      const existe = prev.find((i) => i.presentacionId === prod.presentacionId);
      if (existe) {
        return prev.map((i) =>
          i.presentacionId === prod.presentacionId
            ? { ...i, cantidad: i.cantidad + 1 }
            : i
        );
      }
      return [...prev, { ...prod, cantidad: 1 }];
    });
  };

  const cambiarCantidad = (presentacionId: number, delta: number) => {
    setCarrito((prev) =>
      prev
        .map((i) =>
          i.presentacionId === presentacionId
            ? { ...i, cantidad: Math.max(0, i.cantidad + delta) }
            : i
        )
        .filter((i) => i.cantidad > 0)
    );
  };

  const total = carrito.reduce((acc, i) => acc + i.precio * i.cantidad, 0);
  const recibidoNum = Number(montoRecibido) || 0;
  const vueltoEstimado = metodoPago === 'EFECTIVO' ? Math.max(0, recibidoNum - total) : 0;

  const handleCobrar = async (e: FormEvent) => {
    e.preventDefault();
    if (!turno || carrito.length === 0) return;

    const montoPago = metodoPago === 'EFECTIVO' ? recibidoNum : total;
    if (montoPago < total) {
      setError('El monto recibido es menor al total de la venta.');
      return;
    }

    setError(null);
    setProcesando(true);
    try {
      const venta = await apiFetch<VentaResponse>('/api/v1/pos/ventas', {
        method: 'POST',
        body: JSON.stringify({
          turnoCajaId: turno.id,
          clienteId,
          descuentoTotal: 0,
          detalles: carrito.map((i) => ({
            presentacionId: i.presentacionId,
            cantidadPresentacion: i.cantidad,
            precioUnitario: i.precio,
            descuento: 0,
          })),
          pagos: [
            {
              metodo: metodoPago,
              monto: Number(montoPago.toFixed(2)),
              referencia: referenciaPago.trim() || null,
            },
          ],
        }),
      });
      setTicket(venta);
      setCarrito([]);
      setMontoRecibido('');
      setReferenciaPago('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al registrar la venta');
    } finally {
      setProcesando(false);
    }
  };

  const handleCerrarTurno = async (e: FormEvent) => {
    e.preventDefault();
    if (!turno) return;
    setError(null);
    setProcesando(true);
    try {
      const cerrado = await apiFetch<Turno>(`/api/v1/cash/turnos/${turno.id}/cerrar`, {
        method: 'POST',
        body: JSON.stringify({
          montoCierreDeclarado: Number(montoDeclarado) || 0,
          observaciones: obsCierre.trim() || null,
        }),
      });
      setResumenCierre(cerrado);
      setTurno(null);
      setMostrarCierre(false);
      setMontoDeclarado('');
      setObsCierre('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo cerrar el turno');
    } finally {
      setProcesando(false);
    }
  };

  if (cargandoTurno) {
    return <div className="panel-center">Verificando estado de caja...</div>;
  }

  // Pantalla de Apertura de Turno si la caja está cerrada
  if (!turno) {
    return (
      <div className="panel-center">
        <div className="card opening-card">
          <div className="card-title">
            <Unlock size={22} />
            <h2>Apertura de Turno</h2>
          </div>
          <p className="muted-text">
            Abre un turno en caja para comenzar a cobrar ventas.
          </p>

          {resumenCierre && (
            <div className="alert-success" style={{ marginBottom: '1rem' }}>
              <strong>Último cierre ({resumenCierre.cajaNombre}):</strong> Esperado Q
              {Number(resumenCierre.montoCierreEsperado ?? 0).toFixed(2)} | Declarado Q
              {Number(resumenCierre.montoCierreDeclarado ?? 0).toFixed(2)} | Diferencia Q
              {Number(resumenCierre.diferencia ?? 0).toFixed(2)}
            </div>
          )}

          <form onSubmit={handleAbrirTurno} className="stack">
            <label className="field">
              <span>Caja</span>
              <select
                className="input-plain"
                value={cajaId}
                onChange={(e) => setCajaId(Number(e.target.value))}
              >
                {cajas.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nombre}
                  </option>
                ))}
              </select>
            </label>

            <label className="field">
              <span>Monto de apertura (Q)</span>
              <input
                type="number"
                step="0.01"
                min="0"
                className="input-plain"
                value={montoApertura}
                onChange={(e) => setMontoApertura(e.target.value)}
                required
              />
            </label>

            {error && <div className="alert-error">{error}</div>}

            <button type="submit" className="btn-primary" disabled={procesando}>
              {procesando ? 'Abriendo...' : 'Abrir Turno'}
            </button>
          </form>
        </div>
      </div>
    );
  }

  return (
    <div className="pos-container">
      <div className="pos-status-bar">
        <div className="status-left">
          <span className="badge-open">TURNO #{turno.id} ABIERTO</span>
          <span>{turno.cajaNombre}</span>
          <span className="muted-text">
            Apertura: Q{Number(turno.montoApertura).toFixed(2)}
          </span>
        </div>
        <button
          type="button"
          className="btn-danger btn-sm"
          onClick={() => setMostrarCierre(true)}
        >
          <Lock size={15} />
          Cerrar Turno
        </button>
      </div>

      {error && <div className="alert-error">{error}</div>}

      <div className="pos-grid">
        {/* Columna izquierda: Buscador y resultados */}
        <section className="card">
          <form onSubmit={handleBuscar} className="search-bar">
            <div className="input-icon" style={{ flex: 1 }}>
              <Search size={18} />
              <input
                type="text"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                placeholder="Escanea código de barras, SKU o escribe el nombre..."
                autoFocus
              />
            </div>
            <button type="submit" className="btn-primary">
              Buscar
            </button>
          </form>

          <div className="results-grid">
            {resultados.length === 0 ? (
              <p className="muted-text empty-state">
                Busca un producto (ej. <strong>Agua</strong> o{' '}
                <strong>7401001234567</strong>) para agregarlo al carrito.
              </p>
            ) : (
              resultados.map((p) => (
                <button
                  key={p.presentacionId}
                  type="button"
                  className="product-tile"
                  onClick={() => agregarAlCarrito(p)}
                >
                  <span className="tile-sku">{p.sku}</span>
                  <strong>{p.productoNombre}</strong>
                  <span className="muted-text">{p.presentacionNombre}</span>
                  <span className="tile-price">Q{p.precio.toFixed(2)}</span>
                </button>
              ))
            )}
          </div>
        </section>

        {/* Columna derecha: Carrito y Cobro */}
        <section className="card cart-panel">
          <div className="card-title">
            <ShoppingBag size={20} />
            <h3>Carrito de Venta</h3>
          </div>

          <div className="cart-items">
            {carrito.length === 0 ? (
              <p className="muted-text empty-state">El carrito está vacío.</p>
            ) : (
              carrito.map((item) => (
                <div key={item.presentacionId} className="cart-row">
                  <div className="cart-info">
                    <strong>{item.productoNombre}</strong>
                    <small className="muted-text">
                      {item.presentacionNombre} · Q{item.precio.toFixed(2)}
                    </small>
                  </div>
                  <div className="qty-controls">
                    <button
                      type="button"
                      className="icon-btn"
                      onClick={() => cambiarCantidad(item.presentacionId, -1)}
                    >
                      <Minus size={14} />
                    </button>
                    <span>{item.cantidad}</span>
                    <button
                      type="button"
                      className="icon-btn"
                      onClick={() => cambiarCantidad(item.presentacionId, 1)}
                    >
                      <Plus size={14} />
                    </button>
                  </div>
                  <div className="cart-subtotal">
                    Q{(item.precio * item.cantidad).toFixed(2)}
                  </div>
                  <button
                    type="button"
                    className="icon-btn danger"
                    onClick={() => cambiarCantidad(item.presentacionId, -item.cantidad)}
                  >
                    <Trash2 size={14} />
                  </button>
                </div>
              ))
            )}
          </div>

          <form onSubmit={handleCobrar} className="checkout-box stack">
            <label className="field">
              <span>Cliente</span>
              <select
                className="input-plain"
                value={clienteId}
                onChange={(e) => setClienteId(Number(e.target.value))}
              >
                {clientes.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nit} — {c.nombre}
                  </option>
                ))}
              </select>
            </label>

            <div className="row-2">
              <label className="field">
                <span>Método de pago</span>
                <select
                  className="input-plain"
                  value={metodoPago}
                  onChange={(e) =>
                    setMetodoPago(
                      e.target.value as 'EFECTIVO' | 'TARJETA' | 'TRANSFERENCIA'
                    )
                  }
                >
                  <option value="EFECTIVO">Efectivo</option>
                  <option value="TARJETA">Tarjeta</option>
                  <option value="TRANSFERENCIA">Transferencia</option>
                </select>
              </label>

              {metodoPago === 'EFECTIVO' ? (
                <label className="field">
                  <span>Recibido (Q)</span>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    className="input-plain"
                    value={montoRecibido}
                    onChange={(e) => setMontoRecibido(e.target.value)}
                    placeholder={total.toFixed(2)}
                    required
                  />
                </label>
              ) : (
                <label className="field">
                  <span>Referencia / Voucher</span>
                  <input
                    type="text"
                    className="input-plain"
                    value={referenciaPago}
                    onChange={(e) => setReferenciaPago(e.target.value)}
                    placeholder="Opcional"
                  />
                </label>
              )}
            </div>

            <div className="totals-box">
              <div className="total-line">
                <span>TOTAL A COBRAR</span>
                <strong>Q{total.toFixed(2)}</strong>
              </div>
              {metodoPago === 'EFECTIVO' && (
                <div className="total-line muted-text">
                  <span>Vuelto estimado</span>
                  <span>Q{vueltoEstimado.toFixed(2)}</span>
                </div>
              )}
            </div>

            <button
              type="submit"
              className="btn-primary btn-lg"
              disabled={procesando || carrito.length === 0}
            >
              {procesando ? 'Procesando...' : `Cobrar Q${total.toFixed(2)}`}
            </button>
          </form>
        </section>
      </div>

      {/* Modal Ticket de Venta */}
      {ticket && (
        <div className="modal-backdrop">
          <div className="modal-card ticket-card">
            <div className="ticket-header">
              <CheckCircle2 size={32} color="#16a34a" />
              <h3>Venta Completada</h3>
              <p className="muted-text">{ticket.numeroComprobante}</p>
            </div>
            <div className="ticket-meta">
              <div>
                <strong>Cliente:</strong> {ticket.clienteNombre} ({ticket.clienteNit})
              </div>
            </div>
            <div className="ticket-lines">
              {ticket.detalles.map((d) => (
                <div key={d.id} className="ticket-line">
                  <span>
                    {d.cantidadPresentacion}x {d.productoNombre}
                  </span>
                  <span>Q{Number(d.subtotal).toFixed(2)}</span>
                </div>
              ))}
            </div>
            <div className="ticket-totals">
              <div className="ticket-line muted-text">
                <span>Subtotal gravado</span>
                <span>Q{Number(ticket.subtotalGravado).toFixed(2)}</span>
              </div>
              <div className="ticket-line muted-text">
                <span>IVA incluido</span>
                <span>Q{Number(ticket.impuesto).toFixed(2)}</span>
              </div>
              <div className="ticket-line">
                <strong>Total</strong>
                <strong>Q{Number(ticket.total).toFixed(2)}</strong>
              </div>
              <div className="ticket-line">
                <span>Vuelto</span>
                <span>Q{Number(ticket.vuelto).toFixed(2)}</span>
              </div>
            </div>
            <div className="modal-actions">
              <button
                type="button"
                className="btn-secondary"
                onClick={() => window.print()}
              >
                <Printer size={16} /> Imprimir
              </button>
              <button
                type="button"
                className="btn-primary"
                onClick={() => setTicket(null)}
              >
                Nueva Venta
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Modal Cierre de Turno */}
      {mostrarCierre && (
        <div className="modal-backdrop">
          <div className="modal-card">
            <h3>Cierre de Turno — {turno.cajaNombre}</h3>
            <p className="muted-text" style={{ marginBottom: '1rem' }}>
              Cuenta el efectivo físico en gaveta e ingrésalo para calcular el arqueo.
            </p>
            <form onSubmit={handleCerrarTurno} className="stack">
              <label className="field">
                <span>Efectivo contado en caja (Q)</span>
                <input
                  type="number"
                  step="0.01"
                  min="0"
                  className="input-plain"
                  value={montoDeclarado}
                  onChange={(e) => setMontoDeclarado(e.target.value)}
                  required
                  autoFocus
                />
              </label>
              <label className="field">
                <span>Observaciones</span>
                <input
                  type="text"
                  className="input-plain"
                  value={obsCierre}
                  onChange={(e) => setObsCierre(e.target.value)}
                  placeholder="Opcional"
                />
              </label>
              <div className="modal-actions">
                <button
                  type="button"
                  className="btn-secondary"
                  onClick={() => setMostrarCierre(false)}
                >
                  Cancelar
                </button>
                <button type="submit" className="btn-danger" disabled={procesando}>
                  {procesando ? 'Cerrando...' : 'Confirmar Cierre'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
