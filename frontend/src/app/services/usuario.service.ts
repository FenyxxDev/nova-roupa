import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface UsuarioPerfil {
  readonly id: number;
  readonly username: string;
  readonly nomeCompleto: string;
  readonly email?: string;
  readonly telefoneContato?: string;
  readonly tipoPerfil: string;
  readonly reputacaoMedia: number;
  readonly totalAvaliacoes: number;
  readonly dataCadastro: string;
}

export interface PerfilAtualizacao {
  readonly nomeCompleto: string;
  readonly email?: string;
  readonly telefoneContato?: string;
}

@Injectable({ providedIn: 'root' })
export class UsuarioService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/usuarios`;

  meuPerfil(): Observable<UsuarioPerfil> {
    return this.http.get<UsuarioPerfil>(`${this.apiUrl}/me`);
  }

  atualizarPerfil(dados: PerfilAtualizacao): Observable<UsuarioPerfil> {
    return this.http.put<UsuarioPerfil>(`${this.apiUrl}/me`, dados);
  }
}
