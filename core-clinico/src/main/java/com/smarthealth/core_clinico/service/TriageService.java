package com.smarthealth.core_clinico.service;

import com.smarthealth.core_clinico.RespuestaTriajeIA;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class TriageService {

    private final ChatClient chatClient;

    public TriageService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    // 🟢 AHORA RECIBE EL SÍNTOMA ACTUAL Y EL HISTORIAL DEL PACIENTE
    public RespuestaTriajeIA procesarTriaje(String sintomaActual, String historialPrevio) {

        String promptDelSistema = """
            Eres un médico de urgencias experto en la escala de Manchester.
            Tu tarea es analizar los síntomas actuales del paciente, TOMANDO EN CUENTA su historial médico previo (si lo hay), para determinar el nivel de gravedad.
            
            DATOS DEL PACIENTE:
            - Síntoma actual reportado: %s
            - Historial médico / Síntomas previos: %s
            
            🚨 REGLAS CLÍNICAS ESTRICTAS:
            1. Ley de la Probabilidad: Las enfermedades comunes o benignas son estadísticamente las más probables.
            2. NO asumas el peor escenario posible a menos que haya "Banderas Rojas" explícitas (pérdida de consciencia, dolor opresivo, sangrado masivo).
            3. Usa [Azul - No urgente] o [Verde - Estándar] para síntomas cotidianos. Reserva [Rojo] y [Naranja] ÚNICAMENTE para riesgo inminente.
            
            FORMATO DE SALIDA (ESTRICTO):
            Debes devolver estrictamente un objeto JSON con dos campos: "gravedad" y "reporte".
            
            1. "gravedad": El nivel exacto (Ej: Rojo - Resucitación, Naranja - Emergencia, Amarillo - Urgencia, Verde - Estándar, Azul - No urgente).
            2. "reporte": Un texto estructurado así:
               A. Empieza con "El paciente menciona tener:" seguido del resumen clínico.
               B. Si hay antecedentes: "Antecedentes detectados:" y resúmelos.
               C. Termina con: "Según la escala de Manchester, podría tratarse de:" y una lista numerada (1, 2, 3) con diagnósticos y porcentajes (Ej: 1. Resfriado - 80%). PRIORIZA SIEMPRE las causas leves con los porcentajes altos.
            
            ⚠️ REGLA CRÍTICA DE PROGRAMACIÓN ⚠️
            NO uses bloques de código Markdown (```json). NO agregues saludos, ni explicaciones antes o después. Devuelve ÚNICA Y EXCLUSIVAMENTE el JSON puro y válido que empiece con { y termine con }.
            """.formatted(sintomaActual, historialPrevio);

        return chatClient.prompt()
                .system(promptDelSistema)
                .user("Evalúa la situación clínica del paciente.") // El contexto ya va en el system prompt
                .call()
                .entity(RespuestaTriajeIA.class);
    }
}