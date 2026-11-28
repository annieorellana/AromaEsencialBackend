package cl.duoc.aromaesencial.repository;

import java.util.List;
import java.util.Optional;

import cl.duoc.aromaesencial.model.Producto;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    Optional<Producto> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    List<Producto> findByCategoriaId(Long categoriaId);

    List<Producto> findByOfertaTrue();

    List<Producto> findByNombreContainingIgnoreCase(String texto);

    boolean existsByCategoriaId(Long categoriaId);

    /** Productos con stock crítico (stock <= stock_critico), para el reporte del administrador. */
    @Query("SELECT p FROM Producto p WHERE p.stock <= p.stockCritico ORDER BY p.stock ASC")
    List<Producto> findStockCritico();

    /**
     * Bloquea la fila del producto durante la transacción que descuenta o devuelve stock.
     * Evita que dos compras concurrentes vendan la misma unidad.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Producto p WHERE p.id = :id")
    Optional<Producto> findByIdForUpdate(@Param("id") Long id);
}
