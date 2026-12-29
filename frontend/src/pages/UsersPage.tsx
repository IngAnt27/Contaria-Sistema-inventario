import { useEffect, useState } from 'react';
import { Pencil, Plus, UserCog } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

interface UsuarioItem {
  id: number;
  nombreCompleto: string;
  username: string;
  email: string;
  rol: string;
  activo: boolean;
  sucursalIds: number[];
  sucursalNombres: string[];
}

interface RolSimple {
  id: number;
  nombre: string;
}

interface SucursalSimple {
  id: number;
  codigo: string;
  nombre: string;
}

export function UsersPage() {
  const { token, usuario: usuarioActual } = useAuth();
  const [usuarios, setUsuarios] = useState<UsuarioItem[]>([]);
  const [roles, setRoles] = useState<RolSimple[]>([]);
  const [sucursales, setSucursales] = useState<SucursalSimple[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const [showForm, setShowForm] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [saving, setSaving] = useState(false);
  const [form, setForm] = useState({
    nombreCompleto: '',
    username: '',
    email: '',
    password: '',
    rol: 'CAJERO',
    activo: true,
    sucursalIds: [] as number[],
  });

  const cargarTodo = async () => {
    setLoading(true);
    setError('');
    try {
      const [resU, resC] = await Promise.all([
        fetch('/api/v1/usuarios', { headers: { Authorization: `Bearer ${token}` } }),
        fetch('/api/v1/usuarios/catalogos', { headers: { Authorization: `Bearer ${token}` } }),
      ]);
      if (!resU.ok) throw new Error(`Error ${resU.status} al cargar usuarios`);
      if (!resC.ok) throw new Error(`Error ${resC.status} al cargar catálogos`);
      const uData: UsuarioItem[] = await resU.json();
      const cData: { roles: RolSimple[]; sucursales: SucursalSimple[] } = await resC.json();
      setUsuarios(uData);
      setRoles(cData.roles);
      setSucursales(cData.sucursales);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al cargar usuarios');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    cargarTodo();
  }, []);

  const openCreate = () => {
    setEditingId(null);
    setForm({
      nombreCompleto: '',
      username: '',
      email: '',
      password: '',
      rol: 'CAJERO',
      activo: true,
      sucursalIds: sucursales.length > 0 ? [sucursales[0].id] : [],
    });
    setShowForm(true);
    setError('');
    setMessage('');
  };

  const openEdit = (u: UsuarioItem) => {
    setEditingId(u.id);
    setForm({
      nombreCompleto: u.nombreCompleto,
      username: u.username,
      email: u.email,
      password: '',
      rol: u.rol,
      activo: u.activo,
      sucursalIds: [...u.sucursalIds],
    });
    setShowForm(true);
    setError('');
    setMessage('');
  };

  const toggleSucursal = (id: number) => {
    setForm((prev) => {
      const exists = prev.sucursalIds.includes(id);
      return {
        ...prev,
        sucursalIds: exists
          ? prev.sucursalIds.filter((s) => s !== id)
          : [...prev.sucursalIds, id],
      };
    });
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (form.sucursalIds.length === 0) {
      setError('Debes asignar al menos una sucursal.');
      return;
    }
    if (!editingId && form.password.trim().length < 6) {
      setError('La contraseña inicial debe tener al menos 6 caracteres.');
      return;
    }

    setSaving(true);
    setError('');
    setMessage('');
    try {
      const url = editingId ? `/api/v1/usuarios/${editingId}` : '/api/v1/usuarios';
      const method = editingId ? 'PUT' : 'POST';
      const payload = editingId
        ? {
            nombreCompleto: form.nombreCompleto,
            email: form.email,
            password: form.password.trim() || null,
            rol: form.rol,
            activo: form.activo,
            sucursalIds: form.sucursalIds,
          }
        : {
            nombreCompleto: form.nombreCompleto,
            username: form.username,
            email: form.email,
            password: form.password,
            rol: form.rol,
            sucursalIds: form.sucursalIds,
          };

      const res = await fetch(url, {
        method,
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify(payload),
      });
      if (!res.ok) {
        const body = await res.json().catch(() => null);
        throw new Error(body?.message || body?.error || `Error ${res.status}`);
      }

      setMessage(editingId ? 'Usuario actualizado.' : 'Usuario creado correctamente.');
      setShowForm(false);
      setEditingId(null);
      await cargarTodo();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al guardar usuario');
    } finally {
      setSaving(false);
    }
  };

  const esPropioUsuario =
    editingId !== null &&
    form.username.toLowerCase() === (usuarioActual?.username || '').toLowerCase();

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
          <UserCog size={22} />
          Usuarios y Roles
        </h2>

        <button type="button" className="btn-primary" onClick={openCreate}>
          <Plus size={16} />
          Nuevo Usuario
        </button>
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
            <label>Nombre completo *</label>
            <input
              type="text"
              required
              value={form.nombreCompleto}
              onChange={(e) => setForm({ ...form, nombreCompleto: e.target.value })}
            />
          </div>
          <div>
            <label>Usuario (login) *</label>
            <input
              type="text"
              required
              disabled={editingId !== null}
              value={form.username}
              onChange={(e) => setForm({ ...form, username: e.target.value })}
            />
          </div>
          <div>
            <label>Correo electrónico *</label>
            <input
              type="email"
              required
              value={form.email}
              onChange={(e) => setForm({ ...form, email: e.target.value })}
            />
          </div>
          <div>
            <label>
              {editingId ? 'Nueva contraseña (dejar vacío para no cambiar)' : 'Contraseña inicial *'}
            </label>
            <input
              type="password"
              required={!editingId}
              value={form.password}
              onChange={(e) => setForm({ ...form, password: e.target.value })}
            />
          </div>
          <div>
            <label>Rol *</label>
            <select
              value={form.rol}
              disabled={esPropioUsuario}
              onChange={(e) => setForm({ ...form, rol: e.target.value })}
            >
              {roles.map((r) => (
                <option key={r.id} value={r.nombre}>
                  {r.nombre}
                </option>
              ))}
            </select>
          </div>
          {editingId && (
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', paddingTop: '1.5rem' }}>
              <input
                id="chk-activo"
                type="checkbox"
                checked={form.activo}
                disabled={esPropioUsuario}
                onChange={(e) => setForm({ ...form, activo: e.target.checked })}
              />
              <label htmlFor="chk-activo" style={{ margin: 0 }}>
                Cuenta activa
              </label>
            </div>
          )}

          <div style={{ gridColumn: '1 / -1' }}>
            <label>Sucursales asignadas *</label>
            <div style={{ display: 'flex', gap: '1rem', flexWrap: 'wrap', marginTop: '0.35rem' }}>
              {sucursales.map((s) => (
                <label
                  key={s.id}
                  style={{ display: 'inline-flex', alignItems: 'center', gap: '0.35rem', cursor: 'pointer' }}
                >
                  <input
                    type="checkbox"
                    checked={form.sucursalIds.includes(s.id)}
                    onChange={() => toggleSucursal(s.id)}
                  />
                  {s.nombre}
                </label>
              ))}
            </div>
          </div>

          <div style={{ gridColumn: '1 / -1', display: 'flex', gap: '0.5rem', justifyContent: 'flex-end' }}>
            <button type="button" className="btn-secondary" onClick={() => setShowForm(false)}>
              Cancelar
            </button>
            <button type="submit" className="btn-primary" disabled={saving}>
              {saving ? 'Guardando...' : editingId ? 'Actualizar' : 'Crear Usuario'}
            </button>
          </div>
        </form>
      )}

      <div className="card" style={{ overflowX: 'auto' }}>
        <table className="data-table" style={{ width: '100%' }}>
          <thead>
            <tr>
              <th>Usuario</th>
              <th>Nombre</th>
              <th>Correo</th>
              <th>Rol</th>
              <th>Sucursales</th>
              <th>Estado</th>
              <th>Acciones</th>
            </tr>
          </thead>
          <tbody>
            {loading ? (
              <tr>
                <td colSpan={7} style={{ textAlign: 'center', padding: '1.5rem' }}>
                  Cargando usuarios...
                </td>
              </tr>
            ) : (
              usuarios.map((u) => (
                <tr key={u.id}>
                  <td><code>{u.username}</code></td>
                  <td><strong>{u.nombreCompleto}</strong></td>
                  <td>{u.email}</td>
                  <td>{u.rol}</td>
                  <td>{u.sucursalNombres.join(', ') || '—'}</td>
                  <td>
                    {u.activo ? (
                      <span className="badge-open">ACTIVO</span>
                    ) : (
                      <span className="badge-warn">INACTIVO</span>
                    )}
                  </td>
                  <td>
                    <button
                      type="button"
                      className="btn-secondary btn-sm"
                      onClick={() => openEdit(u)}
                    >
                      <Pencil size={14} />
                      Editar
                    </button>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
