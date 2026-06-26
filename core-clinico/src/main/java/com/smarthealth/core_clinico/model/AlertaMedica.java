package com.smarthealth.core_clinico.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "alertas_medicas")
@Data
public class AlertaMedica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String estado = "PENDIENTE";

    @Column(nullable = false)
    private String telefonoPaciente;

    @Column(nullable = false)
    private String gravedad; // Ej. ALTA, CRITICA

    @Column(columnDefinition = "TEXT")
    private String mensajeOriginal;

    @Column(nullable = false)
    private LocalDateTime fechaHora;

    private boolean atendida; // Para que las enfermeras marquen cuando ya atendieron el caso

    @PrePersist
    protected void onCreate() {
        this.fechaHora = LocalDateTime.now();
        this.atendida = false;
    }


    // Getters y Setters
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

}