package com.smarthealth.core_clinico.controller;

import com.smarthealth.core_clinico.model.AlertaMedica;
import com.smarthealth.core_clinico.model.Cita;
import com.smarthealth.core_clinico.repository.AlertaMedicaRepository;
import com.smarthealth.core_clinico.repository.CitaRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/clinica")
@CrossOrigin(origins = "*") // Crucial para que nuestra página web pueda leer los datos
public class ClinicaController {

    private final CitaRepository citaRepository;
    private final AlertaMedicaRepository alertaRepository;

    public ClinicaController(CitaRepository citaRepository, AlertaMedicaRepository alertaRepository) {
        this.citaRepository = citaRepository;
        this.alertaRepository = alertaRepository;
    }

    // ==========================================
    // ENDPOINT 1: Consultar Historial (GET)
    // ==========================================
    @GetMapping("/historial/{telefono}")
    public ResponseEntity<Map<String, Object>> consultarHistorialSeguro(@PathVariable String telefono) {
        // En un futuro esto buscará en una tabla de Historiales. Por ahora, devolvemos un mock estructurado.
        System.out.println("🔍 OpenClaw consultando historial de: " + telefono);
        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("telefono", telefono);
        respuesta.put("paciente_registrado", true);
        respuesta.put("alergias_conocidas", "Ninguna");
        respuesta.put("ultima_visita", "2025-11-20 - Chequeo general");

        return ResponseEntity.ok(respuesta);
    }

    // ==========================================
    // ENDPOINT 2: Agendar Cita (POST)
    // ==========================================
    @PostMapping("/citas/agendar")
    public ResponseEntity<Map<String, String>> agendarCita(@RequestBody Map<String, String> payload) {
        System.out.println("📅 OpenClaw agendando cita para: " + payload.get("telefono"));

        Cita nuevaCita = new Cita();
        nuevaCita.setTelefonoPaciente(payload.get("telefono"));
        nuevaCita.setMotivo(payload.get("motivo"));

        // Parseamos la fecha que mande OpenClaw (Ej. "2026-03-22T10:30:00")
        DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
        nuevaCita.setFechaHoraCita(LocalDateTime.parse(payload.get("fecha_hora"), formatter));

        citaRepository.save(nuevaCita);

        Map<String, String> respuesta = new HashMap<>();
        respuesta.put("status", "success");
        respuesta.put("mensaje", "Cita agendada correctamente en la base de datos.");
        return ResponseEntity.ok(respuesta);
    }

    // ==========================================
    // ENDPOINT 3: Recibir Análisis Final para el Dashboard (POST)
    // ==========================================
    @PostMapping("/alertas/registrar")
    public ResponseEntity<Map<String, String>> registrarAlertaFinal(@RequestBody Map<String, String> payload) {
        System.out.println("🚨 Recibiendo análisis final de OpenClaw para mostrar en pantalla!");

        AlertaMedica alerta = new AlertaMedica();
        alerta.setTelefonoPaciente(payload.get("telefono"));
        alerta.setGravedad(payload.get("gravedad_calculada")); // El resultado del motor de Manchester
        alerta.setMensajeOriginal(payload.get("sintomas_detallados") + " | Justificación: " + payload.get("justificacion_medica"));

        alertaRepository.save(alerta);

        Map<String, String> respuesta = new HashMap<>();
        respuesta.put("status", "success");
        respuesta.put("mensaje", "Datos recibidos y listos para ser mostrados en la Consola de Enfermería.");
        return ResponseEntity.ok(respuesta);
    }

    // ==========================================
    // ENDPOINT 4: Para que nuestra página WEB lea las alertas (GET)
    // ==========================================
    @GetMapping("/alertas/activas")
    public ResponseEntity<List<AlertaMedica>> obtenerAlertasParaFrontend() {
        // La página web llamará a este endpoint cada 3 segundos para actualizar la pantalla
        return ResponseEntity.ok(alertaRepository.findAll());
    }
}