package com.smarthealth.core_clinico.controller;

import com.smarthealth.core_clinico.model.Paciente;
import com.smarthealth.core_clinico.repository.PacienteRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
// 🟢 AQUÍ ESTABA EL DETALLE: Esta ruta debe ser exclusiva del doctor
@RequestMapping("/api/doctor")
@CrossOrigin(origins = "*")
public class DoctorController {

    private final PacienteRepository pacienteRepository;

    public DoctorController(PacienteRepository pacienteRepository) {
        this.pacienteRepository = pacienteRepository;
    }

    // 1. OBTENER LISTA DE TODOS LOS PACIENTES
    @GetMapping("/pacientes")
    public ResponseEntity<List<Paciente>> obtenerTodosLosPacientes() {
        return ResponseEntity.ok(pacienteRepository.findAll());
    }

    // 2. VER HISTORIAL ESPECÍFICO DE UN PACIENTE POR SU TELÉFONO
    @GetMapping("/pacientes/{telefono}")
    public ResponseEntity<Paciente> obtenerExpediente(@PathVariable String telefono) {
        String telFormat = telefono.startsWith("+") ? telefono : "+" + telefono;

        return pacienteRepository.findByNumeroWhatsapp(telFormat)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}