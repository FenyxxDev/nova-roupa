import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { LoteResponse } from '../../models/lote-response.model';
import { formatarDataHora, formatarReais } from '../../models/proposta.model';
import { AdminResumo, AdminService } from '../../services/admin.service';
import { NotificationService } from '../../services/notification.service';
import { PagamentoPix } from '../../services/pagamento.service';
import { UsuarioPerfil } from '../../services/usuario.service';

type AbaAdmin = 'usuarios' | 'lotes' | 'pagamentos';

@Component({
  selector: 'app-admin',
  templateUrl: './admin.html',
  styleUrl: './admin.css',
})
export class Admin {
  private readonly adminService = inject(AdminService);
  private readonly notificacoes = inject(NotificationService);
  private readonly destroyRef = inject(DestroyRef);

  readonly aba = signal<AbaAdmin>('usuarios');
  readonly carregando = signal(true);
  readonly resumo = signal<AdminResumo | null>(null);
  readonly usuarios = signal<readonly (UsuarioPerfil & { readonly ativo: boolean })[]>([]);
  readonly lotes = signal<readonly LoteResponse[]>([]);
  readonly pagamentos = signal<readonly PagamentoPix[]>([]);

  readonly formatarReais = formatarReais;
  readonly formatarDataHora = formatarDataHora;

  constructor() {
    this.carregarTudo();
  }

  carregarTudo(): void {
    this.carregando.set(true);
    this.adminService.resumo().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (r) => this.resumo.set(r),
      error: () => this.notificacoes.erro('Erro ao carregar resumo administrativo.'),
    });
    this.adminService.usuarios().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (lista) => {
        this.usuarios.set(lista);
        this.carregando.set(false);
      },
      error: () => this.carregando.set(false),
    });
    this.adminService.lotes().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (lista) => this.lotes.set(lista),
      error: () => {},
    });
    this.adminService.pagamentos().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (lista) => this.pagamentos.set(lista),
      error: () => {},
    });
  }

  selecionarAba(aba: AbaAdmin): void {
    this.aba.set(aba);
  }

  alternarUsuario(usuario: UsuarioPerfil & { readonly ativo: boolean }): void {
    const novoStatus = !usuario.ativo;
    this.adminService
      .alterarStatusUsuario(usuario.id, novoStatus)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (atualizado) => {
          this.usuarios.set(this.usuarios().map((u) => (u.id === atualizado.id ? atualizado : u)));
          this.notificacoes.sucesso(
            atualizado.ativo
              ? `Usuário ${atualizado.username} reativado.`
              : `Usuário ${atualizado.username} bloqueado com sucesso.`,
          );
          this.adminService.resumo().pipe(takeUntilDestroyed(this.destroyRef)).subscribe((r) => this.resumo.set(r));
        },
        error: () => this.notificacoes.erro('Não foi possível alterar o status deste usuário.'),
      });
  }

  moderarLote(lote: LoteResponse): void {
    this.adminService
      .moderarLote(lote.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (atualizado) => {
          this.lotes.set(this.lotes().map((l) => (l.id === atualizado.id ? atualizado : l)));
          this.notificacoes.sucesso(`Lote #${atualizado.id} encerrado por moderação.`);
          this.adminService.resumo().pipe(takeUntilDestroyed(this.destroyRef)).subscribe((r) => this.resumo.set(r));
        },
        error: () => this.notificacoes.erro('Erro ao moderar lote.'),
      });
  }
}
