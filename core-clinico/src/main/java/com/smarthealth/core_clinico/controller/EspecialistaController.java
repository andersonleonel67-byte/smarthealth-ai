package com.smarthealth.core_clinico.controller;

import com.smarthealth.core_clinico.model.AlertaMedica;
import com.smarthealth.core_clinico.repository.AlertaMedicaRepository;
import com.smarthealth.core_clinico.service.NotificacionWhatsAppService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/especialista")
@CrossOrigin(origins = "*") // Permite que tu frontend se conecte sin bloqueos de CORS
public class EspecialistaController {

    private final AlertaMedicaRepository alertaRepository;
    private final NotificacionWhatsAppService notificacionService;

    public EspecialistaController(AlertaMedicaRepository alertaRepository, NotificacionWhatsAppService notificacionService) {
        this.alertaRepository = alertaRepository;
        this.notificacionService = notificacionService;
    }

    // 1. OBTENER LISTA DE PENDIENTES (Para llenar la tabla del frontend)
    @GetMapping("/alertas/pendientes")
    public ResponseEntity<List<AlertaMedica>> obtenerAlertasPendientes() {
        return ResponseEntity.ok(alertaRepository.findByEstadoOrderByFechaHoraDesc("PENDIENTE"));
    }

    // 2. MODIFICAR LA GRAVEDAD (Si la IA se equivocó, el médico la corrige)
    @PutMapping("/alertas/{id}/gravedad")
    public ResponseEntity<AlertaMedica> actualizarGravedad(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        AlertaMedica alerta = alertaRepository.findById(id).orElse(null);
        if (alerta == null) return ResponseEntity.notFound().build();

        alerta.setGravedad(payload.get("nuevaGravedad"));
        return ResponseEntity.ok(alertaRepository.save(alerta));
    }

    // 3. APROBAR Y DISPARAR WHATSAPP (El botón final)
    @PostMapping("/alertas/{id}/aprobar")
    public ResponseEntity<String> aprobarAlerta(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        AlertaMedica alerta = alertaRepository.findById(id).orElse(null);
        if (alerta == null) return ResponseEntity.notFound().build();

        // Cambiamos el estado para que desaparezca de la tabla de pendientes
        alerta.setEstado("APROBADA");
        alerta.setAtendida(true);
        alertaRepository.save(alerta);

        // Evaluamos si es urgencia leyendo la gravedad final (ya sea la de la IA o la corregida)
        String gravedadStr = alerta.getGravedad().toLowerCase();
        boolean esUrgencia = gravedadStr.contains("rojo") || gravedadStr.contains("naranja");

        // El frontend puede enviarnos la fecha exacta de la cita, o usamos una por defecto
        String fechaCita = payload.getOrDefault("fechaCita", "Lo contactaremos a la brevedad");

        // 🟢 ¡AQUÍ ES DONDE AHORA SE DISPARA EL WHATSAPP!
        notificacionService.enviarResolucion(alerta.getTelefonoPaciente(), esUrgencia, fechaCita);

        return ResponseEntity.ok("Alerta aprobada y mensaje de WhatsApp en camino.");
    }
}