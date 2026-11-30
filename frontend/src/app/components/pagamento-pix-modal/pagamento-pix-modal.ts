import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, EventEmitter, Input, OnInit, Output, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { interval } from 'rxjs';
import { formatarReais } from '../../models/proposta.model';
import { NotificationService } from '../../services/notification.service';
import { PagamentoPix, PagamentoService } from '../../services/pagamento.service';

@Component({
  selector: 'app-pagamento-pix-modal',
  templateUrl: './pagamento-pix-modal.html',
  styleUrl: './pagamento-pix-modal.css',
})
export class PagamentoPixModal implements OnInit {
  @Input({ required: true }) propostaId!: number;
  @Input() somenteConsulta = false;
  @Output() readonly fechar = new EventEmitter<void>();
  @Output() readonly pago = new EventEmitter<PagamentoPix>();

  private readonly pagamentoService = inject(PagamentoService);
  private readonly notificacoes = inject(NotificationService);
  private readonly destroyRef = inject(DestroyRef);

  readonly pagamento = signal<PagamentoPix | null>(null);
  readonly carregando = signal(true);
  readonly confirmando = signal(false);
  readonly copiado = signal(false);
  readonly erro = signal<string | null>(null);
  readonly formatarReais = formatarReais;

  ngOnInit(): void {
    this.carregarOuGerar();
    interval(5000)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        const atual = this.pagamento();
        if (atual && atual.status === 'PENDENTE') {
          this.atualizarStatusSilencioso();
        }
      });
  }

  private carregarOuGerar(): void {
    this.carregando.set(true);
    this.erro.set(null);
    const req$ = this.somenteConsulta
      ? this.pagamentoService.consultar(this.propostaId)
      : this.pagamentoService.gerarPix(this.propostaId);

    req$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (pag) => {
        this.pagamento.set(pag);
        this.carregando.set(false);
      },
      error: (err: HttpErrorResponse) => {
        this.carregando.set(false);
        this.erro.set(err.error?.message || 'Não foi possível gerar ou carregar a cobrança Pix.');
      },
    });
  }

  private atualizarStatusSilencioso(): void {
    this.pagamentoService
      .consultar(this.propostaId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pag) => {
          const anterior = this.pagamento();
          this.pagamento.set(pag);
          if (anterior?.status !== 'APROVADO' && pag.status === 'APROVADO') {
            this.notificacoes.sucesso('Pagamento Pix confirmado! Negociação concluída.');
            this.pago.emit(pag);
          }
        },
        error: () => {},
      });
  }

  copiarCodigo(): void {
    const codigo = this.pagamento()?.qrCodeCopiaCola;
    if (!codigo || typeof navigator === 'undefined' || !navigator.clipboard) return;
    void navigator.clipboard.writeText(codigo).then(() => {
      this.copiado.set(true);
      this.notificacoes.sucesso('Código Pix Copia e Cola copiado!');
      setTimeout(() => this.copiado.set(false), 3000);
    });
  }

  confirmarSandbox(): void {
    const atual = this.pagamento();
    if (!atual || this.confirmando()) return;
    this.confirmando.set(true);
    this.pagamentoService
      .confirmarSandbox(atual.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (aprovado) => {
          this.pagamento.set(aprovado);
          this.confirmando.set(false);
          this.notificacoes.sucesso('Pagamento Pix confirmado no modo Sandbox!');
          this.pago.emit(aprovado);
        },
        error: () => {
          this.confirmando.set(false);
          this.notificacoes.erro('Falha ao confirmar pagamento no modo Sandbox.');
        },
      });
  }
}
