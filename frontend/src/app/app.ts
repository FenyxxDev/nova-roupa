import { Component, computed, effect, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Toast } from './components/toast/toast';
import { NotificacaoSino } from './components/notificacao-sino/notificacao-sino';
import { AuthService } from './services/auth.service';
import { NotificationService } from './services/notification.service';

/**
 * Shell da SPA: cabeçalho com navegação responsiva, conteúdo roteado,
 * rodapé institucional e a região global de toasts.
 */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Toast, NotificacaoSino],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly notificacoes = inject(NotificationService);

  readonly autenticado = this.auth.autenticado;
  readonly username = this.auth.username;
  readonly podePublicar = computed(() => this.auth.isVendedor());
  readonly isAdmin = computed(() => this.auth.isAdmin());
  readonly menuAberto = signal(false);
  readonly anoAtual = new Date().getFullYear();

  constructor() {
    effect(() => {
      if (this.autenticado()) this.notificacoes.conectarTempoReal();
      else this.notificacoes.desconectarTempoReal();
    });
  }

  alternarMenu(): void {
    this.menuAberto.update((aberto) => !aberto);
  }

  fecharMenu(): void {
    this.menuAberto.set(false);
  }

  sair(): void {
    this.auth.logout();
    this.fecharMenu();
    this.notificacoes.info('Sessão encerrada com segurança.');
    void this.router.navigateByUrl('/');
  }
}
