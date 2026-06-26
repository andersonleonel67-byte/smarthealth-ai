package com.smarthealth.core_clinico;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DiagramaManchesterRepository extends JpaRepository<DiagramaManchester, String> {

    // Esta consulta es ideal para no cargar el JSON completo en memoria
    // cuando solo quieres construir la lista resumida para el prompt de OpenAI
    @Query("SELECT d.id, d.nombre FROM DiagramaManchester d")
    List<Object[]> findAllIdAndNombre();
}