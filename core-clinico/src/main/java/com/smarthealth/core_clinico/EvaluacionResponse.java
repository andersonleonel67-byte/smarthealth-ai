package com.smarthealth.core_clinico;


import java.util.Map;

// Lo que le respondemos a OpenClaw
public record EvaluacionResponse(
        String idDiagrama,
        String tituloDiagrama,
        Double confianzaIA,
        String justificacionIA,
        boolean requiereRevisionHumana,
        Map<String, Object> arbolDecisionesJson // <- ¡Cambiamos String por Map!
) {}