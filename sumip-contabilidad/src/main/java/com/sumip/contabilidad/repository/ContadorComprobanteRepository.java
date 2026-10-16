package com.sumip.contabilidad.repository;

import com.sumip.contabilidad.domain.ContadorComprobante;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ContadorComprobanteRepository extends JpaRepository<ContadorComprobante, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ContadorComprobante> findByClave(String clave);

    /**
     * Crea el contador en cero si todavía no existe. Si otra transacción lo está creando al mismo
     * tiempo, la base hace esperar a esta hasta que aquella termine, en lugar de fallar por clave
     * duplicada; así el bloqueo pesimista de {@link #findByClave} siempre tiene una fila sobre la cual actuar.
     */
    @Modifying
    @Query(value = """
            INSERT INTO contador_comprobante (clave, ultimo_numero, version)
            VALUES (:clave, 0, 0)
            ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    void crearSiNoExiste(@Param("clave") String clave);
}
