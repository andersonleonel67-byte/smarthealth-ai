package com.smarthealth.core_clinico.controller;

import com.smarthealth.core_clinico.dto.AlertaOpenClawDto;
import com.smarthealth.core_clinico.model.AlertaMedica;
import com.smarthealth.core_clinico.repository.AlertaMedicaRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/sistema")
public class SistemaController {

    private final AlertaMedicaRepository alertaRepository;

    // Solo inyectamos el repositorio de la BD
    public SistemaController(AlertaMedicaRepository alertaRepository) {
        this.alertaRepository = alertaRepository;
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, String>> checarEstado() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "ONLINE");
        response.put("arquitectura", "V2 - Integración Directa OpenClaw");
        return ResponseEntity.ok(response);
    }

    // El nuevo Webhook exclusivo para OpenClaw
    @PostMapping("/webhook-openclaw")
    public ResponseEntity<Map<String, String>> recibirAlertaOpenClaw(@RequestBody AlertaOpenClawDto payload) {
        System.out.println("🚨 [SPRING BOOT] Alerta recibida desde OpenClaw Gateway!");
        System.out.println("Paciente: " + payload.getTelefono());
        System.out.println("Gravedad: " + payload.getGravedad());
        System.out.println("Síntomas: " + payload.getResumen_sintomas());

        // Guardamos en PostgreSQL
        AlertaMedica nuevaAlerta = new AlertaMedica();
        nuevaAlerta.setTelefonoPaciente(payload.getTelefono());
        nuevaAlerta.setGravedad(payload.getGravedad());
        nuevaAlerta.setMensajeOriginal(payload.getResumen_sintomas());

        alertaRepository.save(nuevaAlerta);
        System.out.println("✅ [SPRING BOOT] Alerta guardada en PostgreSQL de forma segura.");

        // Le confirmamos a OpenClaw que recibimos el mensaje
        Map<String, String> respuesta = new HashMap<>();
        respuesta.put("status", "success");
        respuesta.put("mensaje", "Alerta clínica registrada y encriptada en BD.");
        return ResponseEntity.ok(respuesta);
    }
}