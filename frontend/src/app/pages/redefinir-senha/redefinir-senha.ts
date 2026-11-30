import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { NotificationService } from '../../services/notification.service';

@Component({
  selector: 'app-redefinir-senha',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './redefinir-senha.html',
  styleUrl: './redefinir-senha.css',
})
export class RedefinirSenha implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly notificacoes = inject(NotificationService);
  private readonly destroyRef = inject(DestroyRef);

  readonly enviando = signal(false);
  readonly erro = signal<string | null>(null);

  readonly formulario = new FormGroup({
    token: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required],
    }),
    novaSenha: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(6), Validators.maxLength(100)],
    }),
    confirmacao: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required],
    }),
  });

  ngOnInit(): void {
    const tokenQuery = this.route.snapshot.queryParamMap.get('token');
    if (tokenQuery) {
      this.formulario.controls.token.setValue(tokenQuery);
    }
  }

  submeter(): void {
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }
    const { token, novaSenha, confirmacao } = this.formulario.getRawValue();
    if (novaSenha !== confirmacao) {
      this.erro.set('A nova senha e a confirmação não coincidem.');
      return;
    }

    this.enviando.set(true);
    this.erro.set(null);

    this.auth
      .redefinirSenha(token.trim(), novaSenha)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.enviando.set(false);
          this.notificacoes.sucesso('Senha redefinida com sucesso! Faça login com a nova senha.');
          void this.router.navigate(['/login']);
        },
        error: (err: HttpErrorResponse) => {
          this.enviando.set(false);
          this.erro.set(err.error?.message || 'Token inválido ou expirado. Solicite uma nova recuperação.');
        },
      });
  }
}
