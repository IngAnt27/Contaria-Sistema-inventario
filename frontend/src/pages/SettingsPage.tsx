import { useEffect, useState } from 'react';
import { Save, Settings } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

interface ConfigNegocio {
  nombreComercial: string;
  razonSocial: string;
  nit: string;
  direccion: string;
  telefono: string;
  regimenTributario: string;
  porcentajeIva: number;
  formatoTicket: string;
  pieTicket: string;
}

export function SettingsPage() {
  const { token } = useAuth();
  const [form, setForm] = useState<ConfigNegocio>({
    nombreComercial: '',
    razonSocial: '',
    nit: 'CF',
    direccion: '',
    telefono: '',
    regimenTributario: 'GENERAL_12',
    porcentajeIva: 12,
    formatoTicket: 'TERMICA_80MM',
    pieTicket: '',
  });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  useEffect(() => {
    const load = async () => {
      setLoading(true);
      setError('');
      try {
        const res = await fetch('/api/v1/configuracion/negocio', {
          headers: { Authorization: `Bearer ${token}` },
        });
        if (!res.ok) throw new Error(`Error ${res.status} al cargar configuración`);
        const data = await res.json();
        setForm({
          nombreComercial: data.nombreComercial || '',
          razonSocial: data.razonSocial || '',
          nit: data.nit || 'CF',
          direccion: data.direccion || '',
          telefono: data.telefono || '',
          regimenTributario: data.regimenTributario || 'GENERAL_12',
          porcentajeIva: data.porcentajeIva ?? 12,
          formatoTicket: data.formatoTicket || 'TERMICA_80MM',
          pieTicket: data.pieTicket || '',
        });
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Error al cargar');
      } finally {
        setLoading(false);
      }
    };
    load();
  }, [token]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    setMessage('');
    try {
      const res = await fetch('/api/v1/configuracion/negocio', {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({
          nombreComercial: form.nombreComercial,
          razonSocial: form.razonSocial,
          nit: form.nit,
          direccion: form.direccion,
          telefono: form.telefono,
          regimenTributario: form.regimenTributario,
          formatoTicket: form.formatoTicket,
          pieTicket: form.pieTicket,
        }),
      });
      if (!res.ok) {
        const body = await res.json().catch(() => null);
        throw new Error(body?.message || body?.error || `Error ${res.status}`);
      }
      const updated = await res.json();
      setForm((prev) => ({
        ...prev,
        porcentajeIva: updated.porcentajeIva ?? prev.porcentajeIva,
      }));
      setMessage('Configuración del negocio guardada correctamente.');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al guardar');
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return <p>Cargando configuración del negocio...</p>;
  }

  return (
    <div style={{ maxWidth: '820px', display: 'flex', flexDirection: 'column', gap: '1rem' }}>
      <h2 style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', margin: 0 }}>
        <Settings size={22} />
        Configuración del Negocio
      </h2>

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

      <form
        onSubmit={handleSubmit}
        className="card"
        style={{
          padding: '1.25rem',
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))',
          gap: '1rem',
        }}
      >
        <div>
          <label>Nombre comercial *</label>
          <input
            type="text"
            required
            value={form.nombreComercial}
            onChange={(e) => setForm({ ...form, nombreComercial: e.target.value })}
          />
        </div>

        <div>
          <label>Razón social</label>
          <input
            type="text"
            value={form.razonSocial}
            onChange={(e) => setForm({ ...form, razonSocial: e.target.value })}
          />
        </div>

        <div>
          <label>NIT del negocio *</label>
          <input
            type="text"
            required
            value={form.nit}
            onChange={(e) => setForm({ ...form, nit: e.target.value })}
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

        <div style={{ gridColumn: '1 / -1' }}>
          <label>Dirección</label>
          <input
            type="text"
            value={form.direccion}
            onChange={(e) => setForm({ ...form, direccion: e.target.value })}
          />
        </div>

        <div>
          <label>Régimen tributario (Guatemala)</label>
          <select
            value={form.regimenTributario}
            onChange={(e) => setForm({ ...form, regimenTributario: e.target.value })}
          >
            <option value="GENERAL_12">Régimen General (IVA 12%)</option>
            <option value="PEQUENO_5">Pequeño Contribuyente (5%)</option>
            <option value="EXENTO">Exento (0%)</option>
          </select>
        </div>

        <div>
          <label>Formato de ticket</label>
          <select
            value={form.formatoTicket}
            onChange={(e) => setForm({ ...form, formatoTicket: e.target.value })}
          >
            <option value="TERMICA_80MM">Térmica 80mm</option>
            <option value="TERMICA_58MM">Térmica 58mm</option>
            <option value="PDF_CARTA">PDF Carta</option>
          </select>
        </div>

        <div style={{ gridColumn: '1 / -1' }}>
          <label>Pie de ticket</label>
          <textarea
            rows={3}
            value={form.pieTicket}
            onChange={(e) => setForm({ ...form, pieTicket: e.target.value })}
            placeholder="Ej. ¡Gracias por su compra! No se aceptan devoluciones después de 7 días."
          />
        </div>

        <div style={{ gridColumn: '1 / -1', display: 'flex', justifyContent: 'flex-end' }}>
          <button type="submit" className="btn-primary" disabled={saving}>
            <Save size={16} />
            {saving ? 'Guardando...' : 'Guardar Configuración'}
          </button>
        </div>
      </form>
    </div>
  );
}
