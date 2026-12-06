import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, signal } from '@angular/core';
import { Observable } from 'rxjs';
import { Cliente, LoginResponse } from '../modelos/customers';
import { navigationForRole, NavigationGroup } from './roles';

@Injectable({ providedIn: 'root' })
export class ServicioCust {
  private readonly api = 'http://localhost:8080/api';
  private readonly tokenKey = 'cacao_token';
  private readonly roleKey = 'cacao_rol';
  private readonly nameKey = 'cacao_nombre';
  readonly rol = signal<string | null>(localStorage.getItem(this.roleKey));
  readonly nombre = signal<string>(localStorage.getItem(this.nameKey) ?? '');
  readonly gruposMenu = signal<NavigationGroup[]>(navigationForRole(this.rol()));

  constructor(private readonly http: HttpClient) {}

  login(username: string, password: string): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${this.api}/auth/login`, { username, password });
  }

  guardarSesion(respuesta: LoginResponse): void {
    localStorage.setItem(this.tokenKey, respuesta.token);
    localStorage.setItem(this.roleKey, respuesta.rol);
    localStorage.setItem(this.nameKey, respuesta.nombreCompleto);
    this.rol.set(respuesta.rol);
    this.nombre.set(respuesta.nombreCompleto);
    this.gruposMenu.set(navigationForRole(respuesta.rol));
  }
  obtenerToken(): string | null { return localStorage.getItem(this.tokenKey); }
  cerrarSesion(): void {
    localStorage.removeItem(this.tokenKey);
    localStorage.removeItem(this.roleKey);
    localStorage.removeItem(this.nameKey);
    this.rol.set(null);
    this.nombre.set('');
    this.gruposMenu.set([]);
  }

  get<T>(path: string): Observable<T> {
    return this.http.get<T>(`${this.api}${path}`, { headers: this.authHeaders() });
  }

  post<T>(path: string, body: unknown): Observable<T> {
    return this.http.post<T>(`${this.api}${path}`, body, { headers: this.authHeaders() });
  }

  put<T>(path: string, body: unknown): Observable<T> {
    return this.http.put<T>(`${this.api}${path}`, body, { headers: this.authHeaders() });
  }

  patch<T>(path: string, body: unknown = null): Observable<T> {
    return this.http.patch<T>(`${this.api}${path}`, body, { headers: this.authHeaders() });
  }

  listarClientes(): Observable<Cliente[]> {
    return this.get<Cliente[]>('/clientes');
  }

  crearCliente(cliente: Omit<Cliente, 'id' | 'activo' | 'fechaRegistro'>): Observable<Cliente> {
    return this.post<Cliente>('/clientes', cliente);
  }

  actualizarCliente(id: number, cliente: Omit<Cliente, 'id' | 'activo' | 'fechaRegistro'>): Observable<Cliente> {
    return this.put<Cliente>(`/clientes/${id}`, cliente);
  }

  cambiarEstado(id: number, activo: boolean): Observable<void> {
    return this.patch<void>(`/clientes/${id}/estado?activo=${activo}`);
  }

  private authHeaders(): HttpHeaders {
    return new HttpHeaders({ Authorization: `Bearer ${this.obtenerToken() ?? ''}` });
  }
}
