package com.anemiaguard.patient.infrastructure.persistence.ubigeo;

import com.anemiaguard.patient.domain.ubigeo.Ubigeo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UbigeoRepository extends JpaRepository<Ubigeo, String> {

    @Query(value = """
            SELECT DISTINCT LEFT(codigo, 2) AS codigo, departamento
            FROM clinical.ubigeos
            WHERE activo = true
            ORDER BY departamento
            """, nativeQuery = true)
    List<Object[]> findDepartamentos();

    @Query(value = """
            SELECT DISTINCT LEFT(codigo, 4) AS codigo, provincia
            FROM clinical.ubigeos
            WHERE LEFT(codigo, 2) = :dep AND activo = true
            ORDER BY provincia
            """, nativeQuery = true)
    List<Object[]> findProvinciasByDep(@Param("dep") String dep);

    @Query(value = """
            SELECT codigo, distrito
            FROM clinical.ubigeos
            WHERE LEFT(codigo, 4) = :prov AND activo = true
            ORDER BY distrito
            """, nativeQuery = true)
    List<Object[]> findDistritosByProv(@Param("prov") String prov);
}
