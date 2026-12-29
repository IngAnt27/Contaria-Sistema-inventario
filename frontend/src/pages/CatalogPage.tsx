import { useEffect, useState, type FormEvent } from 'react';
import {
  FolderPlus,
  Layers,
  Package,
  Plus,
  RefreshCw,
  Search,
  Tag,
} from 'lucide-react';
import { apiFetch } from '../api/client';

interface Categoria {
  id: number;
  nombre: string;
  categoriaPadreId: number | null;
}

interface UnidadMedida {
  id: number;
  nombre: string;
  abreviatura: string;
  permiteDecimales: boolean;
}

interface AtributoConfig {
  id: number;
  codigo: string;
  etiqueta: string;
  tipoDato: 'TEXTO' | 'NUMERO' | 'LISTA' | 'BOOLEANO';
  opciones: string[] | null;
  requerido: boolean;
}

interface ListaPrecio {
  id: number;
  nombre: string;
  esDefault: boolean;
}

interface Precio {
  id: number;
  listaPrecioId: number;
  listaPrecioNombre: string;
  precioFinal: number;
}

interface Presentacion {
  id: number;
  unidadMedidaId: number;
  unidadAbreviatura: string;
  nombre: string;
  codigoBarras: string | null;
  factorConversion: number;
  esDefaultVenta: boolean;
  precios: Precio[];
}

interface Producto {
  id: number;
  sku: string;
  nombre: string;
  descripcion: string | null;
  categoriaId: number | null;
  categoriaNombre: string | null;
  unidadBaseId: number;
  unidadBaseAbreviatura: string;
  stockMinimo: number;
  costoPromedio: number;
  atributos: Record<string, unknown> | null;
  presentaciones: Presentacion[];
}

export function CatalogPage() {
  const [productos, setProductos] = useState<Producto[]>([]);
  const [categorias, setCategorias] = useState<Categoria[]>([]);
  const [unidades, setUnidades] = useState<UnidadMedida[]>([]);
  const [atributosConfig, setAtributosConfig] = useState<AtributoConfig[]>([]);
  const [listasPrecios, setListasPrecios] = useState<ListaPrecio[]>([]);

  const [cargando, setCargando] = useState(true);
  const [filtro, setFiltro] = useState('');
  const [error, setError] = useState<string | null>(null);

  // Modal Nuevo Producto
  const [mostrarNuevo, setMostrarNuevo] = useState(false);
  const [sku, setSku] = useState('');
  const [nombre, setNombre] = useState('');
  const [descripcion, setDescripcion] = useState('');
  const [categoriaId, setCategoriaId] = useState<number>(0);
  const [unidadBaseId, setUnidadBaseId] = useState<number>(0);
  const [stockMinimo, setStockMinimo] = useState('5');
  const [atributosValores, setAtributosValores] = useState<Record<string, unknown>>({});
  const [presNombre, setPresNombre] = useState('Unidad');
  const [presCodigoBarras, setPresCodigoBarras] = useState('');
  const [presFactor, setPresFactor] = useState('1');
  const [presPrecio, setPresPrecio] = useState('');
  const [guardando, setGuardando] = useState(false);

  // Mini formulario de categoría rápida
  const [mostrarNuevaCat, setMostrarNuevaCat] = useState(false);
  const [nuevaCatNombre, setNuevaCatNombre] = useState('');

  // Modal Presentaciones de un producto
  const [prodActivo, setProdActivo] = useState<Producto | null>(null);
  const [addPresUnidadId, setAddPresUnidadId] = useState<number>(0);
  const [addPresNombre, setAddPresNombre] = useState('');
  const [addPresCodigo, setAddPresCodigo] = useState('');
  const [addPresFactor, setAddPresFactor] = useState('1');
  const [addPresPrecio, setAddPresPrecio] = useState('');
  const [guardandoPres, setGuardandoPres] = useState(false);

  const listaDefaultId =
    listasPrecios.find((l) => l.esDefault)?.id ?? listasPrecios[0]?.id ?? 1;

  const cargarTodo = async () => {
    setCargando(true);
    setError(null);
    try {
      const [prodsData, catsData, unidsData, atribsData, listasData] =
        await Promise.all([
          apiFetch<Producto[]>('/api/v1/catalog/productos'),
          apiFetch<Categoria[]>('/api/v1/catalog/categorias'),
          apiFetch<UnidadMedida[]>('/api/v1/catalog/unidades'),
          apiFetch<AtributoConfig[]>('/api/v1/catalog/atributos'),
          apiFetch<ListaPrecio[]>('/api/v1/catalog/listas-precios'),
        ]);
      setProductos(prodsData);
      setCategorias(catsData);
      setUnidades(unidsData);
      setAtributosConfig(atribsData);
      setListasPrecios(listasData);

      if (catsData.length > 0 && categoriaId === 0) setCategoriaId(catsData[0].id);
      if (unidsData.length > 0 && unidadBaseId === 0) {
        setUnidadBaseId(unidsData[0].id);
        setAddPresUnidadId(unidsData[0].id);
      }

      if (prodActivo) {
        const actualizado = prodsData.find((p) => p.id === prodActivo.id) ?? null;
        setProdActivo(actualizado);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al cargar catálogo');
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => {
    cargarTodo();
  }, []);

  const handleCrearCategoria = async (e: FormEvent) => {
    e.preventDefault();
    if (!nuevaCatNombre.trim()) return;
    setError(null);
    try {
      const nueva = await apiFetch<Categoria>('/api/v1/catalog/categorias', {
        method: 'POST',
        body: JSON.stringify({
          nombre: nuevaCatNombre.trim(),
          categoriaPadreId: null,
        }),
      });
      setCategorias((prev) => [...prev, nueva]);
      setCategoriaId(nueva.id);
      setNuevaCatNombre('');
      setMostrarNuevaCat(false);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo crear la categoría');
    }
  };

  const handleCrearProducto = async (e: FormEvent) => {
    e.preventDefault();
    if (!unidadBaseId) {
      setError('Selecciona una unidad base.');
      return;
    }
    setGuardando(true);
    setError(null);

    // Preparar atributos tipados
    const atributosLimpios: Record<string, unknown> = {};
    for (const attr of atributosConfig) {
      const val = atributosValores[attr.codigo];
      if (attr.tipoDato === 'BOOLEANO') {
        atributosLimpios[attr.codigo] = Boolean(val);
      } else if (val !== undefined && val !== '') {
        atributosLimpios[attr.codigo] =
          attr.tipoDato === 'NUMERO' ? Number(val) : String(val).trim();
      }
    }

    try {
      await apiFetch<Producto>('/api/v1/catalog/productos', {
        method: 'POST',
        body: JSON.stringify({
          sku: sku.trim(),
          nombre: nombre.trim(),
          descripcion: descripcion.trim() || null,
          categoriaId: categoriaId || null,
          unidadBaseId,
          stockMinimo: Number(stockMinimo) || 0,
          atributos: atributosLimpios,
          presentaciones: [
            {
              unidadMedidaId: unidadBaseId,
              nombre: presNombre.trim() || 'Unidad',
              codigoBarras: presCodigoBarras.trim() || null,
              factorConversion: Number(presFactor) || 1,
              esDefaultVenta: true,
              precios: [
                {
                  listaPrecioId: listaDefaultId,
                  precioFinal: Number(presPrecio) || 0,
                },
              ],
            },
          ],
        }),
      });
      setMostrarNuevo(false);
      setSku('');
      setNombre('');
      setDescripcion('');
      setStockMinimo('5');
      setAtributosValores({});
      setPresNombre('Unidad');
      setPresCodigoBarras('');
      setPresFactor('1');
      setPresPrecio('');
      await cargarTodo();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al crear producto');
    } finally {
      setGuardando(false);
    }
  };

  const handleAgregarPresentacion = async (e: FormEvent) => {
    e.preventDefault();
    if (!prodActivo) return;
    setGuardandoPres(true);
    setError(null);
    try {
      await apiFetch(`/api/v1/catalog/productos/${prodActivo.id}/presentaciones`, {
        method: 'POST',
        body: JSON.stringify({
          unidadMedidaId: addPresUnidadId || prodActivo.unidadBaseId,
          nombre: addPresNombre.trim(),
          codigoBarras: addPresCodigo.trim() || null,
          factorConversion: Number(addPresFactor) || 1,
          esDefaultVenta: false,
          precios: [
            {
              listaPrecioId: listaDefaultId,
              precioFinal: Number(addPresPrecio) || 0,
            },
          ],
        }),
      });
      setAddPresNombre('');
      setAddPresCodigo('');
      setAddPresFactor('1');
      setAddPresPrecio('');
      await cargarTodo();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'No se pudo agregar la presentación'
      );
    } finally {
      setGuardandoPres(false);
    }
  };

  const filtrados = productos.filter((p) => {
    const q = filtro.trim().toLowerCase();
    if (!q) return true;
    return (
      p.sku.toLowerCase().includes(q) ||
      p.nombre.toLowerCase().includes(q) ||
      (p.categoriaNombre ?? '').toLowerCase().includes(q)
    );
  });

  const totalPresentaciones = productos.reduce(
    (acc, p) => acc + (p.presentaciones?.length ?? 0),
    0
  );

  return (
    <div className="pos-container">
      {/* KPIs */}
      <div className="kpi-grid">
        <div className="card kpi-card">
          <span className="muted-text">Productos Activos</span>
          <strong>{productos.length}</strong>
        </div>
        <div className="card kpi-card">
          <span className="muted-text">Categorías</span>
          <strong>{categorias.length}</strong>
        </div>
        <div className="card kpi-card">
          <span className="muted-text">Presentaciones de Venta</span>
          <strong>{totalPresentaciones}</strong>
        </div>
      </div>

      {error && <div className="alert-error">{error}</div>}

      {/* Tabla de Productos */}
      <div className="card">
        <div className="toolbar">
          <div className="input-icon" style={{ flex: 1, minWidth: 220 }}>
            <Search size={18} />
            <input
              type="text"
              value={filtro}
              onChange={(e) => setFiltro(e.target.value)}
              placeholder="Buscar por SKU, nombre o categoría..."
            />
          </div>

          <button
            type="button"
            className="btn-secondary btn-sm"
            onClick={cargarTodo}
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
              setMostrarNuevo(true);
            }}
          >
            <Plus size={15} />
            Nuevo Producto
          </button>
        </div>

        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>SKU</th>
                <th>Producto</th>
                <th>Categoría</th>
                <th>Unidad Base</th>
                <th className="num">Stock Mín.</th>
                <th className="num">Costo Prom.</th>
                <th>Presentaciones</th>
                <th className="num">Acciones</th>
              </tr>
            </thead>
            <tbody>
              {cargando ? (
                <tr>
                  <td colSpan={8} className="empty-cell">
                    Cargando catálogo...
                  </td>
                </tr>
              ) : filtrados.length === 0 ? (
                <tr>
                  <td colSpan={8} className="empty-cell">
                    No hay productos que coincidan con el filtro.
                  </td>
                </tr>
              ) : (
                filtrados.map((p) => (
                  <tr key={p.id}>
                    <td>
                      <code>{p.sku}</code>
                    </td>
                    <td>
                      <div className="cell-title">
                        <Package size={15} />
                        <strong>{p.nombre}</strong>
                      </div>
                    </td>
                    <td className="muted-text">{p.categoriaNombre || '—'}</td>
                    <td>{p.unidadBaseAbreviatura}</td>
                    <td className="num">{Number(p.stockMinimo ?? 0).toFixed(2)}</td>
                    <td className="num">Q{Number(p.costoPromedio ?? 0).toFixed(2)}</td>
                    <td>
                      <span className="badge-open">
                        {p.presentaciones?.length ?? 0} pres.
                      </span>
                    </td>
                    <td className="num">
                      <button
                        type="button"
                        className="btn-secondary btn-sm"
                        onClick={() => {
                          setError(null);
                          setProdActivo(p);
                          setAddPresUnidadId(p.unidadBaseId);
                        }}
                      >
                        <Layers size={14} />
                        Presentaciones
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Modal Nuevo Producto */}
      {mostrarNuevo && (
        <div className="modal-backdrop">
          <div className="modal-card modal-wide" style={{ maxHeight: '90vh', overflowY: 'auto' }}>
            <h3 style={{ marginBottom: '0.85rem' }}>Crear Nuevo Producto</h3>

            <form onSubmit={handleCrearProducto} className="stack">
              <div className="row-2">
                <label className="field">
                  <span>SKU</span>
                  <input
                    type="text"
                    className="input-plain"
                    value={sku}
                    onChange={(e) => setSku(e.target.value)}
                    placeholder="Ej. BEB-002"
                    required
                    autoFocus
                  />
                </label>

                <label className="field">
                  <span>Nombre del producto</span>
                  <input
                    type="text"
                    className="input-plain"
                    value={nombre}
                    onChange={(e) => setNombre(e.target.value)}
                    placeholder="Ej. Jugo de Naranja 500ml"
                    required
                  />
                </label>
              </div>

              <div className="row-2">
                <label className="field">
                  <span>Categoría</span>
                  <div style={{ display: 'flex', gap: '0.4rem' }}>
                    <select
                      className="input-plain"
                      value={categoriaId}
                      onChange={(e) => setCategoriaId(Number(e.target.value))}
                    >
                      {categorias.map((c) => (
                        <option key={c.id} value={c.id}>
                          {c.nombre}
                        </option>
                      ))}
                    </select>
                    <button
                      type="button"
                      className="btn-secondary btn-sm"
                      title="Nueva categoría"
                      onClick={() => setMostrarNuevaCat((v) => !v)}
                    >
                      <FolderPlus size={15} />
                    </button>
                  </div>
                </label>

                <label className="field">
                  <span>Unidad Base</span>
                  <select
                    className="input-plain"
                    value={unidadBaseId}
                    onChange={(e) => setUnidadBaseId(Number(e.target.value))}
                  >
                    {unidades.map((u) => (
                      <option key={u.id} value={u.id}>
                        {u.nombre} ({u.abreviatura})
                      </option>
                    ))}
                  </select>
                </label>
              </div>

              {mostrarNuevaCat && (
                <div className="card" style={{ background: '#f8fafc', display: 'flex', gap: '0.5rem' }}>
                  <input
                    type="text"
                    className="input-plain"
                    placeholder="Nombre de la nueva categoría..."
                    value={nuevaCatNombre}
                    onChange={(e) => setNuevaCatNombre(e.target.value)}
                  />
                  <button
                    type="button"
                    className="btn-primary btn-sm"
                    onClick={handleCrearCategoria}
                  >
                    Crear
                  </button>
                </div>
              )}

              <div className="row-2">
                <label className="field">
                  <span>Stock mínimo de alerta</span>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    className="input-plain"
                    value={stockMinimo}
                    onChange={(e) => setStockMinimo(e.target.value)}
                  />
                </label>

                <label className="field">
                  <span>Descripción (opcional)</span>
                  <input
                    type="text"
                    className="input-plain"
                    value={descripcion}
                    onChange={(e) => setDescripcion(e.target.value)}
                    placeholder="Detalle breve"
                  />
                </label>
              </div>

              {/* Atributos dinámicos configurados */}
              {atributosConfig.length > 0 && (
                <div className="card" style={{ background: '#f8fafc' }}>
                  <strong style={{ display: 'block', marginBottom: '0.6rem' }}>
                    Atributos del Producto
                  </strong>
                  <div className="row-2">
                    {atributosConfig.map((attr) => (
                      <label key={attr.id} className="field">
                        <span>
                          {attr.etiqueta} {attr.requerido && '*'}
                        </span>
                        {attr.tipoDato === 'LISTA' && attr.opciones ? (
                          <select
                            className="input-plain"
                            value={String(atributosValores[attr.codigo] ?? '')}
                            onChange={(e) =>
                              setAtributosValores((prev) => ({
                                ...prev,
                                [attr.codigo]: e.target.value,
                              }))
                            }
                            required={attr.requerido}
                          >
                            <option value="">Seleccionar...</option>
                            {attr.opciones.map((op) => (
                              <option key={op} value={op}>
                                {op}
                              </option>
                            ))}
                          </select>
                        ) : attr.tipoDato === 'BOOLEANO' ? (
                          <input
                            type="checkbox"
                            checked={Boolean(atributosValores[attr.codigo])}
                            onChange={(e) =>
                              setAtributosValores((prev) => ({
                                ...prev,
                                [attr.codigo]: e.target.checked,
                              }))
                            }
                          />
                        ) : (
                          <input
                            type={attr.tipoDato === 'NUMERO' ? 'number' : 'text'}
                            step={attr.tipoDato === 'NUMERO' ? 'any' : undefined}
                            className="input-plain"
                            value={String(atributosValores[attr.codigo] ?? '')}
                            onChange={(e) =>
                              setAtributosValores((prev) => ({
                                ...prev,
                                [attr.codigo]: e.target.value,
                              }))
                            }
                            required={attr.requerido}
                          />
                        )}
                      </label>
                    ))}
                  </div>
                </div>
              )}

              <div className="card" style={{ background: '#f8fafc' }}>
                <div className="card-title" style={{ marginBottom: '0.6rem' }}>
                  <Tag size={16} />
                  <strong>Presentación Inicial y Precio de Venta</strong>
                </div>
                <div className="row-2" style={{ marginBottom: '0.6rem' }}>
                  <label className="field">
                    <span>Nombre presentación</span>
                    <input
                      type="text"
                      className="input-plain"
                      value={presNombre}
                      onChange={(e) => setPresNombre(e.target.value)}
                      placeholder="Ej. Botella 500ml"
                      required
                    />
                  </label>
                  <label className="field">
                    <span>Código de barras (opcional)</span>
                    <input
                      type="text"
                      className="input-plain"
                      value={presCodigoBarras}
                      onChange={(e) => setPresCodigoBarras(e.target.value)}
                      placeholder="Ej. 7401009999999"
                    />
                  </label>
                </div>
                <div className="row-2">
                  <label className="field">
                    <span>Factor de conversión (a unidad base)</span>
                    <input
                      type="number"
                      step="0.0001"
                      min="0.0001"
                      className="input-plain"
                      value={presFactor}
                      onChange={(e) => setPresFactor(e.target.value)}
                      required
                    />
                  </label>
                  <label className="field">
                    <span>Precio público (Q)</span>
                    <input
                      type="number"
                      step="0.01"
                      min="0"
                      className="input-plain"
                      value={presPrecio}
                      onChange={(e) => setPresPrecio(e.target.value)}
                      placeholder="0.00"
                      required
                    />
                  </label>
                </div>
              </div>

              <div className="modal-actions">
                <button
                  type="button"
                  className="btn-secondary"
                  onClick={() => setMostrarNuevo(false)}
                >
                  Cancelar
                </button>
                <button type="submit" className="btn-primary" disabled={guardando}>
                  {guardando ? 'Guardando...' : 'Guardar Producto'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Presentaciones de un Producto */}
      {prodActivo && (
        <div className="modal-backdrop">
          <div className="modal-card modal-wide" style={{ maxHeight: '90vh', overflowY: 'auto' }}>
            <div className="card-title">
              <Layers size={20} />
              <h3>
                Presentaciones — {prodActivo.nombre} ({prodActivo.sku})
              </h3>
            </div>

            <div className="table-wrap" style={{ marginBottom: '1rem' }}>
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Presentación</th>
                    <th>Código Barras</th>
                    <th className="num">Factor</th>
                    <th className="num">Precio Venta</th>
                  </tr>
                </thead>
                <tbody>
                  {prodActivo.presentaciones.map((pr) => (
                    <tr key={pr.id}>
                      <td>
                        <strong>{pr.nombre}</strong>{' '}
                        {pr.esDefaultVenta && (
                          <span className="badge-open">Default</span>
                        )}
                      </td>
                      <td>
                        <code>{pr.codigoBarras || '—'}</code>
                      </td>
                      <td className="num">
                        {Number(pr.factorConversion).toFixed(2)}{' '}
                        {prodActivo.unidadBaseAbreviatura}
                      </td>
                      <td className="num">
                        <strong>
                          Q
                          {Number(pr.precios?.[0]?.precioFinal ?? 0).toFixed(2)}
                        </strong>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <form
              onSubmit={handleAgregarPresentacion}
              className="card stack"
              style={{ background: '#f8fafc' }}
            >
              <strong>Agregar Nueva Presentación (ej. Six-Pack, Fardo, Caja)</strong>
              <div className="row-2">
                <label className="field">
                  <span>Nombre</span>
                  <input
                    type="text"
                    className="input-plain"
                    value={addPresNombre}
                    onChange={(e) => setAddPresNombre(e.target.value)}
                    placeholder="Ej. Six-Pack"
                    required
                  />
                </label>
                <label className="field">
                  <span>Código de barras</span>
                  <input
                    type="text"
                    className="input-plain"
                    value={addPresCodigo}
                    onChange={(e) => setAddPresCodigo(e.target.value)}
                    placeholder="Opcional"
                  />
                </label>
              </div>
              <div className="row-2">
                <label className="field">
                  <span>Factor de conversión ({prodActivo.unidadBaseAbreviatura})</span>
                  <input
                    type="number"
                    step="0.0001"
                    min="0.0001"
                    className="input-plain"
                    value={addPresFactor}
                    onChange={(e) => setAddPresFactor(e.target.value)}
                    required
                  />
                </label>
                <label className="field">
                  <span>Precio de venta (Q)</span>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    className="input-plain"
                    value={addPresPrecio}
                    onChange={(e) => setAddPresPrecio(e.target.value)}
                    required
                  />
                </label>
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                <button type="submit" className="btn-primary btn-sm" disabled={guardandoPres}>
                  <Plus size={15} />
                  {guardandoPres ? 'Agregando...' : 'Agregar Presentación'}
                </button>
              </div>
            </form>

            <div className="modal-actions">
              <button
                type="button"
                className="btn-primary"
                onClick={() => setProdActivo(null)}
              >
                Cerrar
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
