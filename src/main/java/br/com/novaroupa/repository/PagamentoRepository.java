package br.com.novaroupa.repository;

import br.com.novaroupa.model.Pagamento;
import br.com.novaroupa.model.StatusPagamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PagamentoRepository extends JpaRepository<Pagamento, Long> {

    List<Pagamento> findByPropostaIdOrderByDataCriacaoDesc(Long propostaId);

    Optional<Pagamento> findTopByPropostaIdOrderByDataCriacaoDesc(Long propostaId);

    Optional<Pagamento> findByIdExterno(String idExterno);

    long countByStatus(StatusPagamento status);

    @Query("SELECT COALESCE(SUM(p.valorTotal), 0.0) FROM Pagamento p WHERE p.status = :status")
    double sumValorTotalByStatus(@Param("status") StatusPagamento status);
}
