package com.smarthealth.core_clinico.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "pacientes")
public class Paciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime fechaRegistro;

    @Column(columnDefinition = "TEXT")
    private String nivelGravedadPreliminar; // Aquí guardaremos el historial de síntomas

    private String nombre;

    private String numeroWhatsapp;

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDateTime fechaRegistro) { this.fechaRegistro = fechaRegistro; }

    public String getNivelGravedadPreliminar() { return nivelGravedadPreliminar; }
    public void setNivelGravedadPreliminar(String nivelGravedadPreliminar) { this.nivelGravedadPreliminar = nivelGravedadPreliminar; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getNumeroWhatsapp() { return numeroWhatsapp; }
    public void setNumeroWhatsapp(String numeroWhatsapp) { this.numeroWhatsapp = numeroWhatsapp; }
}