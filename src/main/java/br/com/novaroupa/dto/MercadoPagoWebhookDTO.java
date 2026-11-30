package br.com.novaroupa.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Payload de notificação Webhook enviado pelo Mercado Pago. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MercadoPagoWebhookDTO(
        String action,
        String type,
        WebhookData data
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WebhookData(String id) {}
}
