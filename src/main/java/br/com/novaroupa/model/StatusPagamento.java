package br.com.novaroupa.model;

/** Estados do ciclo de vida de uma cobrança Pix/Gateway. */
public enum StatusPagamento {
    PENDENTE,
    APROVADO,
    REJEITADO,
    CANCELADO,
    EXPIRADO
}
