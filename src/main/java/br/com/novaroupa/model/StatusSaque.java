package br.com.novaroupa.model;

/** Estados do ciclo de vida de uma solicitação de saque Pix pelo vendedor. */
public enum StatusSaque {
    SOLICITADO,
    PROCESSANDO,
    CONCLUIDO,
    REJEITADO
}
