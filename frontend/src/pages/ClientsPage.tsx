import { useEffect, useState } from 'react';
import { Pencil, Plus, Search, ShieldCheck, Trash2, Users } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

interface Cliente {
  id: number;
  nit: string;
  nombre: string;
  telefono: string | null;
  email: string | null;
  direccion: string | null;
  listaPrecioId: number | null;
  listaPrecioNombre: string | null;
}

const EMPTY_FORM = {
  nit: '',
  nombre: '',
  telefono: '',
  email: '',
  direccion: '',
};

export function ClientsPage() {
  const { token, usuario } = useAuth();
  const [clientes, setClientes] = useState<Cliente[]>([]);
  const [q, setQ] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const [editingId, setEditingId] = useState<number | null>(null);
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState(EMPTY_FORM);
  const [saving, setSaving] = useState(false);

  const puedeEditar = ['ADMIN', 'SUPERVISOR', 'CAJERO'].includes(
    usuario?.rol ?? ''
  );

  const fetchClientes = async (query = '') => {
    setLoading(true);
    setError('');
    try {
      const url = query.trim()
        ? `/api/v1/parties/clientes?q=${encodeURIComponent(query.trim())}`
        : '/api/v1/parties/clientes';
      const res = await fetch(url, {
        headers: { Authorization: `Bearer ${token}` },
      });
      if (!res.ok) throw new Error(`Error ${res.status} al cargar clientes`);
      const data: Cliente[] = await res.json();
      setClientes(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al cargar clientes');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchClientes();
  }, []);

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    fetchClientes(q);
  };

  const openCreate = () => {
    setEditingId(null);
    setForm(EMPTY_FORM);
    setShowForm(true);
    setError('');
    setMessage('');
  };

  const openEdit = (c: Cliente) => {
    setEditingId(c.id);
    setForm({
      nit: c.nit || '',
      nombre: c.nombre || '',
      telefono: c.telefono || '',
      email: c.email || '',
      direccion: c.direccion || '',
    });
    setShowForm(true);
    setError('');
    setMessage('');
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!form.nombre.trim()) {
      setError('El nombre del cliente es obligatorio.');
      return;
    }
    setSaving(true);
    setError('');
    setMessage('');
    try {
      const url = editingId
        ? `/api/v1/parties/clientes/${editingId}`
        : '/api/v1/parties/clientes';
      const method = editingId ? 'PUT' : 'POST';

      const res = await fetch(url, {
        method,
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({
          nit: form.nit.trim().toUpperCase() || 'CF',
          nombre: form.nombre.trim(),
          telefono: form.telefono.trim() || null,
          email: form.email.trim() || null,
          direccion: form.direccion.trim() || null,
          listaPrecioId: null,
        }),
      });

      if (!res.ok) {
        const body = await res.json().catch(() => null);
        throw new Error(body?.message || body?.error || `Error ${res.status}`);
      }

      setMessage(editingId ? 'Cliente actualizado.' : 'Cliente creado.');
      setShowForm(false);
      setEditingId(null);
      setForm(EMPTY_FORM);
      await fetchClientes(q);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al guardar cliente');
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (c: Cliente) => {
    if (c.nit?.toUpperCase() === 'CF') return;
    if (!window.confirm(`¿Desactivar al cliente "${c.nombre}"?`)) return;

    setError('');
    setMessage('');
    try {
      const res = await fetch(`/api/v1/parties/clientes/${c.id}`, {
        method: 'DELETE',
        headers: { Authorization: `Bearer ${token}` },
      });
      if (!res.ok) throw new Error(`Error ${res.status} al desactivar cliente`);
      setMessage('Cliente desactivado.');
      await fetchClientes(q);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al desactivar');
    }
  };

  const isEditingCF =
    editingId !== null && form.nit.trim().toUpperCase() === 'CF';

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
          <Users size={22} />
          Clientes
        </h2>

        <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
          <form onSubmit={handleSearch} style={{ display: 'flex', gap: '0.5rem' }}>
            <input
              type="text"
              placeholder="Buscar por NIT o nombre..."
              value={q}
              onChange={(e) => setQ(e.target.value)}
              style={{ minWidth: '220px' }}
            />
            <button type="submit" className="btn-secondary">
              <Search size={16} />
              Buscar
            </button>
          </form>

          {puedeEditar && (
            <button type="button" className="btn-primary" onClick={openCreate}>
              <Plus size={16} />
              Nuevo Cliente
            </button>
          )}
        </div>
      </div>

      {error && <div className="alert-error">{error}</div>}
      {message && (
        <div
          style={{
            padding: '0.75rem 1rem',
            borderRadius: '8px',
            background: '#ecfdf5',
            color: '#065f46',
            border: '1px solid #a7f3d0',
          }}
        >
          {message}
        </div>
      )}

      {showForm && (
        <form
          onSubmit={handleSubmit}
          className="card"
          style={{
            padding: '1rem',
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))',
            gap: '0.75rem',
          }}
        >
          <div>
            <label>NIT</label>
            <input
              type="text"
              value={form.nit}
              disabled={isEditingCF}
              placeholder="Ej. 1234567-8 o CF"
              onChange={(e) => setForm({ ...form, nit: e.target.value })}
            />
          </div>
          <div>
            <label>Nombre completo *</label>
            <input
              type="text"
              required
              value={form.nombre}
              onChange={(e) => setForm({ ...form, nombre: e.target.value })}
            />
          </div>
          <div>
            <label>Teléfono</label>
            <input
              type="text"
              value={form.telefono}
              onChange={(e) => setForm({ ...form, telefono: e.target.value })}
            />
          </div>
          <div>
            <label>Correo electrónico</label>
            <input
              type="email"
              value={form.email}
              onChange={(e) => setForm({ ...form, email: e.target.value })}
            />
          </div>
          <div style={{ gridColumn: '1 / -1' }}>
            <label>Dirección</label>
            <input
              type="text"
              value={form.direccion}
              onChange={(e) => setForm({ ...form, direccion: e.target.value })}
            />
          </div>
          <div style={{ gridColumn: '1 / -1', display: 'flex', gap: '0.5rem', justifyContent: 'flex-end' }}>
            <button
              type="button"
              className="btn-secondary"
              onClick={() => setShowForm(false)}
            >
              Cancelar
            </button>
            <button type="submit" className="btn-primary" disabled={saving}>
              {saving ? 'Guardando...' : editingId ? 'Actualizar' : 'Guardar'}
            </button>
          </div>
        </form>
      )}

      <div className="card" style={{ overflowX: 'auto' }}>
        <table className="data-table" style={{ width: '100%' }}>
          <thead>
            <tr>
              <th>NIT</th>
              <th>Nombre</th>
              <th>Teléfono</th>
              <th>Correo</th>
              <th>Dirección</th>
              {puedeEditar && <th>Acciones</th>}
            </tr>
          </thead>
          <tbody>
            {loading ? (
              <tr>
                <td colSpan={6} style={{ textAlign: 'center', padding: '1.5rem' }}>
                  Cargando clientes...
                </td>
              </tr>
            ) : clientes.length === 0 ? (
              <tr>
                <td colSpan={6} style={{ textAlign: 'center', padding: '1.5rem' }}>
                  No se encontraron clientes.
                </td>
              </tr>
            ) : (
              clientes.map((c) => {
                const esCF = c.nit?.toUpperCase() === 'CF';
                return (
                  <tr key={c.id}>
                    <td>
                      <strong>{c.nit}</strong>{' '}
                      {esCF && (
                        <span
                          title="Cliente por defecto protegido"
                          style={{
                            display: 'inline-flex',
                            alignItems: 'center',
                            gap: '2px',
                            fontSize: '0.75rem',
                            color: '#0f766e',
                          }}
                        >
                          <ShieldCheck size={14} />
                        </span>
                      )}
                    </td>
                    <td>{c.nombre}</td>
                    <td>{c.telefono || '—'}</td>
                    <td>{c.email || '—'}</td>
                    <td>{c.direccion || '—'}</td>
                    {puedeEditar && (
                      <td>
                        <div style={{ display: 'flex', gap: '0.4rem' }}>
                          <button
                            type="button"
                            className="btn-secondary btn-sm"
                            onClick={() => openEdit(c)}
                            title="Editar"
                          >
                            <Pencil size={14} />
                          </button>
                          {!esCF && (
                            <button
                              type="button"
                              className="btn-secondary btn-sm"
                              onClick={() => handleDelete(c)}
                              title="Desactivar"
                            >
                              <Trash2 size={14} />
                            </button>
                          )}
                        </div>
                      </td>
                    )}
                  </tr>
                );
              })
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
