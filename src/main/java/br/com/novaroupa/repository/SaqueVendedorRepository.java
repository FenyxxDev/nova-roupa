package br.com.novaroupa.repository;

import br.com.novaroupa.model.SaqueVendedor;
import br.com.novaroupa.model.StatusSaque;
import br.com.novaroupa.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface SaqueVendedorRepository extends JpaRepository<SaqueVendedor, Long> {

    List<SaqueVendedor> findByVendedorOrderByDataSolicitacaoDesc(Usuario vendedor);

    List<SaqueVendedor> findAllByOrderByDataSolicitacaoDesc();

    long countByStatus(StatusSaque status);

    @Query("SELECT COALESCE(SUM(s.valor), 0.0) FROM SaqueVendedor s WHERE s.vendedor = :vendedor AND s.status IN :statuses")
    double sumValorByVendedorAndStatusIn(@Param("vendedor") Usuario vendedor,
                                         @Param("statuses") Collection<StatusSaque> statuses);
}
