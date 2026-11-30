import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { formatarDataHora, formatarReais } from '../../models/proposta.model';
import { CarteiraResumo, CarteiraService } from '../../services/carteira.service';
import { NotificationService } from '../../services/notification.service';

@Component({
  selector: 'app-carteira',
  imports: [FormsModule],
  templateUrl: './carteira.html',
  styleUrl: './carteira.css',
})
export class Carteira {
  private readonly carteiraService = inject(CarteiraService);
  private readonly notificacoes = inject(NotificationService);
  private readonly destroyRef = inject(DestroyRef);

  readonly carregando = signal(true);
  readonly resumo = signal<CarteiraResumo | null>(null);
  readonly salvandoChave = signal(false);
  readonly solicitandoSaque = signal(false);

  chavePixInput = '';
  valorSaqueInput: number | null = null;

  readonly formatarReais = formatarReais;
  readonly formatarDataHora = formatarDataHora;

  constructor() {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.carteiraService
      .resumo()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (dados) => {
          this.resumo.set(dados);
          this.chavePixInput = dados.chavePix || '';
          this.carregando.set(false);
        },
        error: () => {
          this.carregando.set(false);
          this.notificacoes.erro('Não foi possível carregar os dados da carteira.');
        },
      });
  }

  salvarChavePix(): void {
    const chave = this.chavePixInput.trim();
    if (chave.length < 5) {
      this.notificacoes.erro('Informe uma chave Pix válida.');
      return;
    }
    this.salvandoChave.set(true);
    this.carteiraService
      .atualizarChavePix(chave)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.salvandoChave.set(false);
          this.notificacoes.sucesso('Chave Pix salva com sucesso.');
          this.carregar();
        },
        error: (err: HttpErrorResponse) => {
          this.salvandoChave.set(false);
          this.notificacoes.erro(err.error?.message || 'Erro ao salvar chave Pix.');
        },
      });
  }

  preencherSaldoTotal(): void {
    const saldo = this.resumo()?.saldoDisponivel ?? 0;
    if (saldo > 0) {
      this.valorSaqueInput = saldo;
    }
  }

  solicitarSaque(): void {
    const valor = Number(this.valorSaqueInput);
    if (!valor || valor < 10) {
      this.notificacoes.erro('O valor mínimo para saque Pix é R$ 10,00.');
      return;
    }
    const chave = this.chavePixInput.trim();
    if (!chave) {
      this.notificacoes.erro('Cadastre sua chave Pix antes de solicitar o saque.');
      return;
    }

    this.solicitandoSaque.set(true);
    this.carteiraService
      .sacar(valor, chave)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (saque) => {
          this.solicitandoSaque.set(false);
          this.valorSaqueInput = null;
          this.notificacoes.sucesso(
            `Saque #${saque.id} de ${this.formatarReais(saque.valor)} solicitado para ${saque.chavePix}.`,
          );
          this.carregar();
        },
        error: (err: HttpErrorResponse) => {
          this.solicitandoSaque.set(false);
          this.notificacoes.erro(err.error?.message || 'Não foi possível solicitar o saque.');
        },
      });
  }
}
