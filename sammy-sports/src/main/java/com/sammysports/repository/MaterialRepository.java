package com.sammysports.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sammysports.model.Material;

import jakarta.persistence.LockModeType;

public interface MaterialRepository extends JpaRepository<Material, Long> {

    @Query("select m from Material m join fetch m.categoriaMaterial left join fetch m.proveedor "
            + "where m.activo = true order by m.nombreMaterial")
    List<Material> activos();

    /** Bloquea la fila para que dos consumos a la vez no dejen el stock en negativo. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Material m where m.codigo = :codigo and m.activo = true")
    Optional<Material> bloquearPorCodigo(@Param("codigo") String codigo);

    @Query("select m from Material m join fetch m.categoriaMaterial left join fetch m.proveedor where m.codigo = :codigo")
    Optional<Material> buscarPorCodigo(@Param("codigo") String codigo);

    boolean existsByCodigo(String codigo);

    /** Todos los códigos, incluso de insumos ocultos (eliminados): sirve para no repetir nunca un SKU. */
    @Query("select m.codigo from Material m")
    List<String> todosLosCodigos();
}
