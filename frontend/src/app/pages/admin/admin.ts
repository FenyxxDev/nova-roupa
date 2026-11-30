import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { LoteResponse } from '../../models/lote-response.model';
import { formatarDataHora, formatarReais } from '../../models/proposta.model';
import { AdminResumo, AdminService } from '../../services/admin.service';
import { SaqueItem, StatusSaque } from '../../services/carteira.service';
import { NotificationService } from '../../services/notification.service';
import { PagamentoPix } from '../../services/pagamento.service';
import { UsuarioPerfil } from '../../services/usuario.service';

type AbaAdmin = 'usuarios' | 'lotes' | 'pagamentos' | 'saques';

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
  readonly saques = signal<readonly SaqueItem[]>([]);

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
    this.adminService.saques().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (lista) => this.saques.set(lista),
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
              : `Usuário ${atualizado.username} bloqueado.`,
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

  processarSaque(saque: SaqueItem, status: StatusSaque): void {
    const observacao = status === 'CONCLUIDO' ? 'Repasse Pix confirmado pelo financeiro.' : 'Saque estornado pelo administrador.';
    this.adminService
      .processarSaque(saque.id, status, observacao)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (atualizado) => {
          this.saques.set(this.saques().map((s) => (s.id === atualizado.id ? atualizado : s)));
          this.notificacoes.sucesso(
            status === 'CONCLUIDO'
              ? `Saque #${atualizado.id} marcado como pago (${atualizado.comprovanteRef}).`
              : `Saque #${atualizado.id} rejeitado e valor estornado ao vendedor.`,
          );
          this.adminService.resumo().pipe(takeUntilDestroyed(this.destroyRef)).subscribe((r) => this.resumo.set(r));
        },
        error: () => this.notificacoes.erro('Erro ao processar solicitação de saque.'),
      });
  }
}
