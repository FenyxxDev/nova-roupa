/** Mensagem trocada entre comprador e vendedor dentro de uma proposta. */
export interface MensagemResposta {
  readonly id: number;
  readonly propostaId: number;
  readonly autor: string;
  readonly conteudo: string;
  readonly dataCriacao: string;
}

export interface MensagemEnvio {
  readonly conteudo: string;
}
