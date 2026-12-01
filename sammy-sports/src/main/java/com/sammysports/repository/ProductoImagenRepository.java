package com.sammysports.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.sammysports.model.Producto;
import com.sammysports.model.ProductoImagen;

public interface ProductoImagenRepository extends JpaRepository<ProductoImagen, Long> {

    @Query("select i from ProductoImagen i join fetch i.producto where i.producto in :productos order by i.orden")
    List<ProductoImagen> deProductos(Collection<Producto> productos);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ProductoImagen i where i.producto = :producto")
    void borrarDe(Producto producto);
}
