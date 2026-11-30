import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { PagamentoPix } from './pagamento.service';

export type StatusSaque = 'SOLICITADO' | 'PROCESSANDO' | 'CONCLUIDO' | 'REJEITADO';

export interface SaqueItem {
  readonly id: number;
  readonly vendedor: string;
  readonly valor: number;
  readonly chavePix: string;
  readonly status: StatusSaque;
  readonly comprovanteRef?: string;
  readonly observacao?: string;
  readonly dataSolicitacao: string;
  readonly dataProcessamento?: string;
}

export interface CarteiraResumo {
  readonly saldoDisponivel: number;
  readonly totalBrutoVendido: number;
  readonly totalTaxasPlataforma: number;
  readonly totalLiquidoGanho: number;
  readonly totalSacado: number;
  readonly totalEmProcessamento: number;
  readonly chavePix?: string;
  readonly taxaPlataformaPercentual: number;
  readonly saques: readonly SaqueItem[];
  readonly recebimentos: readonly PagamentoPix[];
}

@Injectable({ providedIn: 'root' })
export class CarteiraService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/carteira`;

  resumo(): Observable<CarteiraResumo> {
    return this.http.get<CarteiraResumo>(`${this.baseUrl}/resumo`);
  }

  atualizarChavePix(chavePix: string): Observable<{ chavePix: string }> {
    return this.http.put<{ chavePix: string }>(`${this.baseUrl}/chave-pix`, { chavePix });
  }

  sacar(valor: number, chavePix?: string): Observable<SaqueItem> {
    return this.http.post<SaqueItem>(`${this.baseUrl}/sacar`, {
      valor,
      ...(chavePix ? { chavePix } : {}),
    });
  }
}
