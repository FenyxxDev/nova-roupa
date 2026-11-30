import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export type StatusPagamento = 'PENDENTE' | 'APROVADO' | 'REJEITADO' | 'CANCELADO' | 'EXPIRADO';

export interface PagamentoPix {
  readonly id: number;
  readonly propostaId: number;
  readonly gateway: 'MERCADO_PAGO' | 'SANDBOX_PIX' | string;
  readonly idExterno?: string;
  readonly valorTotal: number;
  readonly taxaPlataformaPercentual?: number;
  readonly valorTaxaPlataforma?: number;
  readonly valorLiquidoVendedor?: number;
  readonly status: StatusPagamento;
  readonly qrCodeCopiaCola?: string;
  readonly qrCodeBase64?: string;
  readonly ticketUrl?: string;
  readonly dataCriacao: string;
  readonly dataExpiracao?: string;
}

@Injectable({ providedIn: 'root' })
export class PagamentoService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/pagamentos`;

  gerarPix(propostaId: number): Observable<PagamentoPix> {
    return this.http.post<PagamentoPix>(`${this.baseUrl}/proposta/${propostaId}/pix`, {});
  }

  consultar(propostaId: number): Observable<PagamentoPix> {
    return this.http.get<PagamentoPix>(`${this.baseUrl}/proposta/${propostaId}`);
  }

  confirmarSandbox(pagamentoId: number): Observable<PagamentoPix> {
    return this.http.post<PagamentoPix>(`${this.baseUrl}/${pagamentoId}/confirmar-sandbox`, {});
  }
}
