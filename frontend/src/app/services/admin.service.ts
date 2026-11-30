import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { LoteResponse } from '../models/lote-response.model';
import { SaqueItem, StatusSaque } from './carteira.service';
import { PagamentoPix } from './pagamento.service';
import { UsuarioPerfil } from './usuario.service';

export interface AdminResumo {
  readonly totalUsuarios: number;
  readonly usuariosAtivos: number;
  readonly totalLotes: number;
  readonly lotesDisponiveis: number;
  readonly totalPropostas: number;
  readonly pagamentosAprovados: number;
  readonly pagamentosPendentes: number;
  readonly volumeFinanceiroAprovado: number;
  readonly receitaPlataforma: number;
  readonly totalRepassadoVendedores: number;
  readonly saquesPendentes: number;
  readonly taxaPlataformaPercentual: number;
}

@Injectable({ providedIn: 'root' })
export class AdminService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/admin`;

  resumo(): Observable<AdminResumo> {
    return this.http.get<AdminResumo>(`${this.baseUrl}/resumo`);
  }

  usuarios(): Observable<readonly (UsuarioPerfil & { readonly ativo: boolean })[]> {
    return this.http.get<readonly (UsuarioPerfil & { readonly ativo: boolean })[]>(`${this.baseUrl}/usuarios`);
  }

  alterarStatusUsuario(id: number, ativo: boolean): Observable<UsuarioPerfil & { readonly ativo: boolean }> {
    return this.http.patch<UsuarioPerfil & { readonly ativo: boolean }>(`${this.baseUrl}/usuarios/${id}/status`, { ativo });
  }

  lotes(): Observable<readonly LoteResponse[]> {
    return this.http.get<readonly LoteResponse[]>(`${this.baseUrl}/lotes`);
  }

  moderarLote(id: number): Observable<LoteResponse> {
    return this.http.patch<LoteResponse>(`${this.baseUrl}/lotes/${id}/moderar`, {});
  }

  pagamentos(): Observable<readonly PagamentoPix[]> {
    return this.http.get<readonly PagamentoPix[]>(`${this.baseUrl}/pagamentos`);
  }

  saques(): Observable<readonly SaqueItem[]> {
    return this.http.get<readonly SaqueItem[]>(`${this.baseUrl}/saques`);
  }

  processarSaque(id: number, status: StatusSaque, observacao?: string): Observable<SaqueItem> {
    return this.http.patch<SaqueItem>(`${this.baseUrl}/saques/${id}/status`, { status, observacao });
  }
}
