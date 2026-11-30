import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface CepEndereco {
  readonly cep: string;
  readonly logradouro: string;
  readonly bairro: string;
  readonly localidade: string;
  readonly uf: string;
  readonly freteEstimado: number;
  readonly prazoDiasUteis: number;
}

@Injectable({ providedIn: 'root' })
export class LogisticaService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/logistica`;

  consultarCep(cep: string, pesoKg?: number): Observable<CepEndereco> {
    const limpo = cep.replace(/\D/g, '');
    let params = new HttpParams();
    if (pesoKg && pesoKg > 0) {
      params = params.set('pesoKg', pesoKg.toString());
    }
    return this.http.get<CepEndereco>(`${this.baseUrl}/cep/${limpo}`, { params });
  }
}
