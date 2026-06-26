package com.smarthealth.core_clinico;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map; // Importación necesaria para el Map

@Entity
@Table(name = "diagramas_manchester")
@Getter // Si usas Lombok, esto te ahorra escribir los getters manualmente
@Setter // Si usas Lombok, esto te ahorra escribir los setters manualmente
@NoArgsConstructor
@AllArgsConstructor
public class DiagramaManchester {

    @Id
    @Column(length = 10)
    private String id;

    @Column(nullable = false)
    private String nombre;

    // Magia de Hibernate 6: Mapeo directo de JSONB a Map
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "datos_json", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> datosJson;

    @Column(name = "fecha_creacion", insertable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion", insertable = false, updatable = false)
    private LocalDateTime fechaActualizacion;

    // --- Getters y Setters Manuales (en caso de que no prefieras usar Lombok) ---

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public Map<String, Object> getDatosJson() { return datosJson; }
    public void setDatosJson(Map<String, Object> datosJson) { this.datosJson = datosJson; }

    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public LocalDateTime getFechaActualizacion() { return fechaActualizacion; }
}