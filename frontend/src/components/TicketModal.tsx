import { useEffect, useState } from 'react';
import { Ban, Printer, X } from 'lucide-react';
import { apiFetch } from '../api/client';

export interface VentaTicketDetalle {
  id: number;
  sku: string;
  productoNombre: string;
  presentacionNombre: string;
  cantidadPresentacion: number;
  precioUnitario: number;
  descuento: number;
  subtotal: number;
}

export interface VentaTicketPago {
  id: number;
  metodo: string;
  monto: number;
  referencia: string | null;
}

export interface VentaTicketData {
  id: number;
  numeroComprobante: string;
  clienteNit: string;
  clienteNombre: string;
  usuario: string;
  fechaVenta: string;
  subtotalGravado: number;
  impuesto: number;
  descuentoTotal: number;
  total: number;
  vuelto: number;
  estado: string;
  detalles: VentaTicketDetalle[];
  pagos: VentaTicketPago[];
}

interface ConfigNegocio {
  nombreComercial: string;
  razonSocial: string | null;
  nit: string;
  direccion: string | null;
  telefono: string | null;
  formatoTicket: 'TERMICA_80MM' | 'TERMICA_58MM' | 'PDF_CARTA' | string;
  pieTicket: string | null;
}

interface TicketModalProps {
  venta: VentaTicketData;
  onClose: () => void;
  puedeAnular?: boolean;
  anulando?: boolean;
  onAnular?: (ventaId: number) => void;
}

export function TicketModal({
  venta,
  onClose,
  puedeAnular = false,
  anulando = false,
  onAnular,
}: TicketModalProps) {
  const [config, setConfig] = useState<ConfigNegocio | null>(null);

  useEffect(() => {
    apiFetch<ConfigNegocio>('/api/v1/configuracion/negocio')
      .then(setConfig)
      .catch(() => setConfig(null));
  }, []);

  const formato = config?.formatoTicket || 'TERMICA_80MM';
  const anchoCss =
    formato === 'TERMICA_58MM'
      ? '58mm'
      : formato === 'PDF_CARTA'
        ? '190mm'
        : '80mm';

  const esAnulada = venta.estado === 'ANULADA';

  return (
    <div className="modal-backdrop">
      <style>{`
        @media print {
          body * {
            visibility: hidden !important;
          }
          #printable-ticket,
          #printable-ticket * {
            visibility: visible !important;
          }
          #printable-ticket {
            position: fixed !important;
            left: 0 !important;
            top: 0 !important;
            width: ${anchoCss} !important;
            max-width: ${anchoCss} !important;
            margin: 0 !important;
            padding: 3mm !important;
            border: none !important;
            box-shadow: none !important;
            background: #fff !important;
            color: #000 !important;
          }
          @page {
            margin: 0;
          }
        }
      `}</style>

      <div
        className="modal-card"
        style={{
          width: 'auto',
          maxWidth: '95vw',
          maxHeight: '92vh',
          overflowY: 'auto',
          display: 'flex',
          flexDirection: 'column',
          gap: '1rem',
        }}
      >
        {/* Barra superior de acciones (no se imprime) */}
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: '0.75rem',
          }}
        >
          <strong>Vista previa ({formato.replace('_', ' ')})</strong>
          <div style={{ display: 'flex', gap: '0.5rem' }}>
            {puedeAnular && !esAnulada && onAnular && (
              <button
                type="button"
                className="btn-danger btn-sm"
                onClick={() => onAnular(venta.id)}
                disabled={anulando}
              >
                <Ban size={15} />
                {anulando ? 'Anulando...' : 'Anular'}
              </button>
            )}
            <button
              type="button"
              className="btn-primary btn-sm"
              onClick={() => window.print()}
            >
              <Printer size={15} />
              Imprimir
            </button>
            <button
              type="button"
              className="btn-secondary btn-sm"
              onClick={onClose}
            >
              <X size={15} />
              Cerrar
            </button>
          </div>
        </div>

        {/* Área imprimible del ticket */}
        <div
          id="printable-ticket"
          style={{
            width: anchoCss,
            margin: '0 auto',
            padding: '12px',
            background: '#ffffff',
            color: '#111111',
            border: '1px dashed #cbd5e1',
            fontFamily: '"Courier New", Courier, monospace',
            fontSize: formato === 'TERMICA_58MM' ? '11px' : '12px',
            lineHeight: 1.35,
          }}
        >
          {/* Encabezado del negocio */}
          <div style={{ textAlign: 'center', marginBottom: '8px' }}>
            <div style={{ fontWeight: 700, fontSize: '1.15em' }}>
              {config?.nombreComercial || 'CONTARIA POS'}
            </div>
            {config?.razonSocial && <div>{config.razonSocial}</div>}
            <div>NIT: {config?.nit || 'CF'}</div>
            {config?.direccion && <div>{config.direccion}</div>}
            {config?.telefono && <div>Tel: {config.telefono}</div>}
          </div>

          {esAnulada && (
            <div
              style={{
                textAlign: 'center',
                fontWeight: 700,
                border: '1px solid #000',
                padding: '3px',
                margin: '6px 0',
              }}
            >
              *** VENTA ANULADA ***
            </div>
          )}

          <div style={{ borderTop: '1px dashed #000', margin: '6px 0' }} />

          {/* Datos del comprobante */}
          <div>Ticket: <strong>{venta.numeroComprobante}</strong></div>
          <div>Fecha: {new Date(venta.fechaVenta).toLocaleString('es-GT')}</div>
          <div>Cajero: {venta.usuario}</div>
          <div>Cliente: {venta.clienteNombre}</div>
          <div>NIT Cliente: {venta.clienteNit}</div>

          <div style={{ borderTop: '1px dashed #000', margin: '6px 0' }} />

          {/* Detalle de productos */}
          <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 'inherit' }}>
            <thead>
              <tr style={{ borderBottom: '1px dashed #000' }}>
                <th style={{ textAlign: 'left', paddingBottom: '3px' }}>Cant. / Prod.</th>
                <th style={{ textAlign: 'right', paddingBottom: '3px' }}>Subt.</th>
              </tr>
            </thead>
            <tbody>
              {venta.detalles.map((d) => (
                <tr key={d.id}>
                  <td style={{ paddingTop: '4px', verticalAlign: 'top' }}>
                    <div>{d.productoNombre}</div>
                    <div style={{ fontSize: '0.9em' }}>
                      {Number(d.cantidadPresentacion).toFixed(2)} {d.presentacionNombre} x Q
                      {Number(d.precioUnitario).toFixed(2)}
                    </div>
                  </td>
                  <td style={{ textAlign: 'right', paddingTop: '4px', verticalAlign: 'top' }}>
                    Q{Number(d.subtotal).toFixed(2)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>

          <div style={{ borderTop: '1px dashed #000', margin: '6px 0' }} />

          {/* Totales */}
          <div style={{ display: 'flex', justifyContent: 'space-between' }}>
            <span>Subtotal gravado:</span>
            <span>Q{Number(venta.subtotalGravado).toFixed(2)}</span>
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between' }}>
            <span>IVA incluido:</span>
            <span>Q{Number(venta.impuesto).toFixed(2)}</span>
          </div>
          {Number(venta.descuentoTotal) > 0 && (
            <div style={{ display: 'flex', justifyContent: 'space-between' }}>
              <span>Descuento:</span>
              <span>-Q{Number(venta.descuentoTotal).toFixed(2)}</span>
            </div>
          )}
          <div
            style={{
              display: 'flex',
              justifyContent: 'space-between',
              fontWeight: 700,
              fontSize: '1.15em',
              marginTop: '4px',
            }}
          >
            <span>TOTAL:</span>
            <span>Q{Number(venta.total).toFixed(2)}</span>
          </div>

          <div style={{ borderTop: '1px dashed #000', margin: '6px 0' }} />

          {/* Pagos y vuelto */}
          {venta.pagos.map((p) => (
            <div key={p.id} style={{ display: 'flex', justifyContent: 'space-between' }}>
              <span>
                {p.metodo}
                {p.referencia ? ` (${p.referencia})` : ''}:
              </span>
              <span>Q{Number(p.monto).toFixed(2)}</span>
            </div>
          ))}
          <div style={{ display: 'flex', justifyContent: 'space-between' }}>
            <span>Vuelto:</span>
            <span>Q{Number(venta.vuelto).toFixed(2)}</span>
          </div>

          {/* Pie de ticket */}
          <div style={{ borderTop: '1px dashed #000', margin: '8px 0 6px' }} />
          <div style={{ textAlign: 'center', whiteSpace: 'pre-wrap' }}>
            {config?.pieTicket || '¡Gracias por su compra!'}
          </div>
        </div>
      </div>
    </div>
  );
}
