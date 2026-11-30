package br.com.novaroupa.dto;

/** Indicadores gerenciais e financeiros consolidados para o backoffice administrativo. */
public record AdminResumoDTO(
        long totalUsuarios,
        long usuariosAtivos,
        long totalLotes,
        long lotesDisponiveis,
        long totalPropostas,
        long pagamentosAprovados,
        long pagamentosPendentes,
        double volumeFinanceiroAprovado,
        double receitaPlataforma,
        double totalRepassadoVendedores,
        long saquesPendentes,
        double taxaPlataformaPercentual
) {}
