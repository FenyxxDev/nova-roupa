import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { NotificationService } from '../../services/notification.service';
import { RegistroRequest } from '../../models/registro-request.model';

@Component({
  selector: 'app-cadastro',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './cadastro.html',
  styleUrl: './cadastro.css',
})
export class Cadastro {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly notificacoes = inject(NotificationService);
  private readonly destroyRef = inject(DestroyRef);

  readonly enviando = signal(false);
  readonly erro = signal<string | null>(null);
  readonly senhaVisivel = signal(false);

  readonly formulario = new FormGroup({
    username: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(3), Validators.maxLength(100)],
    }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(6), Validators.maxLength(100)],
    }),
    nomeCompleto: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(150)],
    }),
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email, Validators.maxLength(254)],
    }),
    telefoneContato: new FormControl('', {
      nonNullable: true,
      validators: [Validators.maxLength(30)],
    }),
    tipoPerfil: new FormControl<'COMPRADOR' | 'VENDEDOR'>('COMPRADOR', {
      nonNullable: true,
      validators: [Validators.required],
    }),
  });

  alternarSenha(): void {
    this.senhaVisivel.update((v) => !v);
  }

  submeter(): void {
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    this.enviando.set(true);
    this.erro.set(null);

    const bruto = this.formulario.getRawValue();
    const dados: RegistroRequest = {
      ...bruto,
      username: bruto.username.trim(),
      nomeCompleto: bruto.nomeCompleto.trim(),
      email: bruto.email.trim(),
      telefoneContato: bruto.telefoneContato.trim(),
    };

    this.auth
      .registrar(dados)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.enviando.set(false);
          this.notificacoes.sucesso('Conta criada com sucesso! Seja bem-vindo(a).');
          void this.router.navigate(['/catalogo']);
        },
        error: (falha: HttpErrorResponse) => {
          this.enviando.set(false);
          const corpo = falha.error as { message?: unknown } | null;
          if (falha.status === 0) {
            this.erro.set('Não foi possível contactar o servidor. Verifique a conexão e tente novamente.');
          } else if (falha.status === 409) {
            this.erro.set('Este nome de usuário já está em uso. Escolha outro.');
          } else if (falha.status === 400) {
            this.erro.set(
              corpo && typeof corpo.message === 'string'
                ? corpo.message
                : 'Dados inválidos. Verifique os campos informados.',
            );
          } else if (corpo && typeof corpo.message === 'string') {
            this.erro.set(corpo.message);
          } else {
            this.erro.set('Não foi possível realizar o cadastro no momento. Tente novamente.');
          }
        },
      });
  }
}
