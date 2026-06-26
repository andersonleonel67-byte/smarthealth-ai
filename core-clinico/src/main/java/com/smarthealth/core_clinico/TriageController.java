package com.smarthealth.core_clinico;

import com.smarthealth.core_clinico.service.TriageService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/triage")
@CrossOrigin(origins = "*") // Ajusta esto después por seguridad si es necesario
public class TriageController {

    private final TriageService triageService;

    public TriageController(TriageService triageService) {
        this.triageService = triageService;
    }

    @PostMapping("/evaluar")
    public ResponseEntity<RespuestaTriajeIA> evaluarPaciente(@RequestBody EvaluacionRequest request) {

        if (request.sintomas() == null || request.sintomas().trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        // 🟢 AQUÍ ESTÁ EL CAMBIO: Le pasamos el síntoma y un "historial" por defecto
        String historialPorDefecto = "Ninguno (Evaluación directa por API REST)";

        RespuestaTriajeIA respuesta = triageService.procesarTriaje(request.sintomas(), historialPorDefecto);

        return ResponseEntity.ok(respuesta);
    }
}