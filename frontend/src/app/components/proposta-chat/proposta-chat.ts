import { Component, DestroyRef, Input, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { MensagemResposta } from '../../models/mensagem.model';
import { AuthService } from '../../services/auth.service';
import { MensagemService } from '../../services/mensagem.service';
import { NotificationService } from '../../services/notification.service';

@Component({
  selector: 'app-proposta-chat',
  imports: [FormsModule],
  templateUrl: './proposta-chat.html',
  styleUrl: './proposta-chat.css',
})
export class PropostaChat implements OnInit {
  @Input({ required: true }) propostaId!: number;
  @Input() outroUsuario = 'Parceiro';

  private readonly mensagemService = inject(MensagemService);
  private readonly auth = inject(AuthService);
  private readonly notificacoes = inject(NotificationService);
  private readonly destroyRef = inject(DestroyRef);

  readonly usuarioAtual = this.auth.username;
  readonly mensagens = signal<readonly MensagemResposta[]>([]);
  readonly carregando = signal(true);
  readonly enviando = signal(false);
  novoTexto = '';

  ngOnInit(): void {
    this.carregarMensagens();
  }

  carregarMensagens(): void {
    this.carregando.set(true);
    this.mensagemService
      .listar(this.propostaId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pagina) => {
          this.mensagens.set(pagina.content);
          this.carregando.set(false);
        },
        error: () => {
          this.carregando.set(false);
          this.notificacoes.erro('Não foi possível carregar as mensagens da negociação.');
        },
      });
  }

  enviar(): void {
    const texto = this.novoTexto.trim();
    if (!texto || this.enviando()) return;

    this.enviando.set(true);
    this.mensagemService
      .enviar(this.propostaId, texto)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (nova) => {
          this.mensagens.set([...this.mensagens(), nova]);
          this.novoTexto = '';
          this.enviando.set(false);
        },
        error: () => {
          this.enviando.set(false);
          this.notificacoes.erro('Erro ao enviar mensagem. Tente novamente.');
        },
      });
  }

  formatarHora(dataIso: string): string {
    if (!dataIso) return '';
    try {
      const d = new Date(dataIso);
      return d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) + ' ' + d.toLocaleDateString([], { day: '2-digit', month: '2-digit' });
    } catch {
      return dataIso;
    }
  }
}
