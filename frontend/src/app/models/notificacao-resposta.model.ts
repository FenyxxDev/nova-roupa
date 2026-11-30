/** Notificação persistida do usuário no backend. */
export interface NotificacaoFeed {
  readonly id: number;
  readonly tipo: string;
  readonly mensagem: string;
  readonly dadosJson?: string;
  readonly lida: boolean;
  readonly dataCriacao: string;
}
