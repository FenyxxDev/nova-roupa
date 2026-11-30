import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { MensagemEnvio, MensagemResposta } from '../models/mensagem.model';
import { Page } from '../models/page.model';

@Injectable({ providedIn: 'root' })
export class MensagemService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/propostas`;

  listar(propostaId: number, page = 0, size = 50): Observable<Page<MensagemResposta>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<MensagemResposta>>(`${this.baseUrl}/${propostaId}/mensagens`, { params });
  }

  enviar(propostaId: number, conteudo: string): Observable<MensagemResposta> {
    const payload: MensagemEnvio = { conteudo };
    return this.http.post<MensagemResposta>(`${this.baseUrl}/${propostaId}/mensagens`, payload);
  }
}
