package com.sammysports.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.sammysports.model.Producto;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    /** Producto visible en la tienda, buscado por el productId del frontend. */
    Optional<Producto> findBySlugAndActivoTrue(String slug);

    Optional<Producto> findBySlug(String slug);

    boolean existsBySlug(String slug);

    boolean existsByCodigo(String codigo);

    /** Catalogo de la tienda: solo productos y categorias visibles. */
    @Query("select p from Producto p join fetch p.categoria c "
            + "where p.activo = true and c.activa = true order by c.idCategoria, p.nombreProducto")
    List<Producto> catalogoPublico();

    /** Catalogo del panel: todo, incluidos los ocultos. */
    @Query("select p from Producto p join fetch p.categoria c order by p.idProducto desc")
    List<Producto> catalogoAdmin();

    @Query("select p from Producto p join fetch p.categoria c where p.slug = :slug")
    Optional<Producto> buscarConCategoria(String slug);
}
