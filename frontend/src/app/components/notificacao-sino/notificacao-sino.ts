import { Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { NotificationService } from '../../services/notification.service';
import { NotificacaoFeed } from '../../models/notificacao-resposta.model';

@Component({
  selector: 'app-notificacao-sino',
  templateUrl: './notificacao-sino.html',
  styleUrl: './notificacao-sino.css',
})
export class NotificacaoSino {
  private readonly notificationService = inject(NotificationService);
  private readonly router = inject(Router);

  readonly aberto = signal(false);
  readonly naoLidas = this.notificationService.naoLidas;
  readonly feed = this.notificationService.feedNotificacoes;

  alternar(): void {
    this.aberto.update((v) => !v);
    if (this.aberto()) {
      this.notificationService.carregarFeed();
    }
  }

  fechar(): void {
    this.aberto.set(false);
  }

  marcarComoLida(notificacao: NotificacaoFeed, event: Event): void {
    event.stopPropagation();
    if (!notificacao.lida) {
      this.notificationService.marcarComoLida(notificacao.id);
    }
  }

  clicarNotificacao(notificacao: NotificacaoFeed): void {
    if (!notificacao.lida) {
      this.notificationService.marcarComoLida(notificacao.id);
    }
    this.fechar();
    void this.router.navigate(['/propostas']);
  }

  formatarData(iso: string): string {
    if (!iso) return '';
    try {
      const d = new Date(iso);
      return d.toLocaleDateString([], { day: '2-digit', month: '2-digit' }) + ' ' + d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    } catch {
      return iso;
    }
  }
}
