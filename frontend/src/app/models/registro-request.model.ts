/** Dados para criação de uma nova conta de usuário. */
export interface RegistroRequest {
  readonly username: string;
  readonly password: string;
  readonly nomeCompleto: string;
  readonly email?: string;
  readonly telefoneContato?: string;
  readonly tipoPerfil: 'COMPRADOR' | 'VENDEDOR';
}
