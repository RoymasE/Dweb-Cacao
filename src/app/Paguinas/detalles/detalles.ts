import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ServicioCust } from '../../Servicios/serviciocust';
import { roleLabel } from '../../Servicios/roles';

interface Resumen {
  totalCosechadoKg: number;
  stockDisponibleGranosKg: number;
  stockDisponiblePolvoKg: number;
  totalVentasUsd: number;
  lotesEnFermentacion: number;
  pedidosPendientes: number;
  alertasTemperaturaActivas: number;
  totalExportadoKg: number;
}
@Component({
  selector: 'app-detalles',
  standalone: false,
  templateUrl: './detalles.html',
  styleUrl: './detalles.css',
})
export class Detalles implements OnInit {
  resumen: Resumen | null = null;
  error = '';
  cargando = true;
  readonly roleLabel = roleLabel;
  readonly indicadores: { key: keyof Resumen; label: string; unit: string }[] = [
    { key: 'totalCosechadoKg', label: 'Total cosechado', unit: 'kg' },
    { key: 'stockDisponibleGranosKg', label: 'Granos disponibles', unit: 'kg' },
    { key: 'stockDisponiblePolvoKg', label: 'Polvo disponible', unit: 'kg' },
    { key: 'totalVentasUsd', label: 'Ventas totales', unit: 'USD' },
    { key: 'lotesEnFermentacion', label: 'Lotes fermentando', unit: 'lotes' },
    { key: 'pedidosPendientes', label: 'Pedidos pendientes', unit: 'pedidos' },
    { key: 'alertasTemperaturaActivas', label: 'Alertas de temperatura', unit: 'alertas' },
    { key: 'totalExportadoKg', label: 'Cacao exportado', unit: 'kg' },
  ];

  constructor(public readonly api: ServicioCust, private readonly changeDetector: ChangeDetectorRef) {}

  ngOnInit(): void {
    this.api.get<Resumen>('/dashboard/resumen').subscribe({
      next: (resumen) => {
        this.resumen = resumen;
        this.cargando = false;
        this.changeDetector.markForCheck();
      },
      error: (error: HttpErrorResponse) => {
        this.error = error.status === 0 ? 'No se pudo conectar con el backend.' : `No se pudo cargar el panel (error ${error.status}).`;
        this.cargando = false;
        this.changeDetector.markForCheck();
      },
    });
  }
}
