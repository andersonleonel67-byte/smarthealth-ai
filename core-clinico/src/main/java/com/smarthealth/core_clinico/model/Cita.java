package com.smarthealth.core_clinico.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "citas_medicas")
@Data
public class Cita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String telefonoPaciente;

    @Column(nullable = false)
    private LocalDateTime fechaHoraCita;

    @Column(columnDefinition = "TEXT")
    private String motivo;

    private String estado; // Ej. "PROGRAMADA", "CANCELADA", "COMPLETADA"

    @PrePersist
    protected void onCreate() {
        this.estado = "PROGRAMADA";
    }
}