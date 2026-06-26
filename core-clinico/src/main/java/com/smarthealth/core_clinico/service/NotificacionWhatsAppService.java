package com.smarthealth.core_clinico.service;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

@Service
public class NotificacionWhatsAppService {

    private final String nodejsSenderUrl;
    private final String sessionsDir;

    public NotificacionWhatsAppService(
            @Value("${smarthealth.whatsapp.sender-url:http://127.0.0.1:3000/enviar-mensaje}") String nodejsSenderUrl,
            @Value("${smarthealth.openclaw.sessions-dir:./runtime/openclaw/sessions}") String sessionsDir) {
        this.nodejsSenderUrl = nodejsSenderUrl;
        this.sessionsDir = sessionsDir;
    }

    public void enviarResolucion(String telefono, boolean esUrgencia, String fechaCita) {

        CompletableFuture.runAsync(() -> {
            try {
                // 1. Limpiamos el número de teléfono
                String tempNum = telefono.replace(" ", "").trim();
                final String numLimpio = tempNum.startsWith("+") ? tempNum : "+" + tempNum;

                // 2. Preparamos el mensaje final
                String mensajeFinal;
                if (esUrgencia) {
                    mensajeFinal = "🚨 *ALERTA MÉDICA*\nEl especialista ha revisado sus síntomas. Por favor, acuda *DE INMEDIATO* al área de urgencias de la clínica. Su caso ha sido priorizado.";
                } else {
                    mensajeFinal = "✅ *Cita Confirmada*\nEl especialista ha revisado su caso. Lo esperamos en la clínica el día:\n📅 *" + fechaCita + "*\n\nPor favor llegue 10 minutos antes.";
                }

                // =========================================================
                // PASO A: DISPARAR EL MENSAJE VÍA NODE.JS
                // =========================================================
                JsonObject requestBody = new JsonObject();
                requestBody.addProperty("telefono", numLimpio);
                requestBody.addProperty("mensaje", mensajeFinal);

                HttpClient client = HttpClient.newHttpClient();
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(nodejsSenderUrl))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(requestBody.toString()))
                        .build();

                // Disparamos y nos olvidamos. Si falla (porque Node aún no está prendido), solo avisamos.
                try {
                    client.send(request, HttpResponse.BodyHandlers.ofString());
                    System.out.println("✅ [NODE-SENDER] Orden de envío mandada a Node.js para: " + numLimpio);
                } catch (Exception e) {
                    System.err.println("⚠️ [NODE-SENDER] Node.js no respondió (¿Está apagado?): " + e.getMessage());
                }

                // =========================================================
                // PASO B: EL "HACK" DE INCEPTION (Inyectar memoria falsa)
                // =========================================================
                inyectarRecuerdoFalsoEnOpenClaw(numLimpio, mensajeFinal);

            } catch (Exception e) {
                System.err.println("❌ [CORE] Error en el flujo de notificación: " + e.getMessage());
            }
        });
    }

    private void inyectarRecuerdoFalsoEnOpenClaw(String numLimpio, String mensajeFinal) {
        try {
            java.io.File dir = new java.io.File(sessionsDir);
            if (!dir.exists() || !dir.isDirectory()) {
                System.err.println("⚠️ [INCEPTION] La carpeta no existe: " + sessionsDir);
                return;
            }

            String numeroSinPlus = numLimpio.replace("+", "");
            java.io.File sessionFile = null;
            String lastValidId = null;

            java.io.File[] archivos = dir.listFiles((d, name) -> name.endsWith(".jsonl"));

            if (archivos != null) {
                for (java.io.File file : archivos) {
                    try {
                        String contenido = java.nio.file.Files.readString(file.toPath());
                        if (contenido.contains(numeroSinPlus)) {
                            sessionFile = file;

                            // Extraemos el ID del último mensaje para encadenar el nuestro
                            String[] lineas = contenido.split("\n");
                            for (int i = lineas.length - 1; i >= 0; i--) {
                                if (lineas[i].contains("\"type\":\"message\"") && lineas[i].contains("\"id\":\"")) {
                                    JsonObject ultimaLinea = new Gson().fromJson(lineas[i], JsonObject.class);
                                    if (ultimaLinea.has("id")) {
                                        lastValidId = ultimaLinea.get("id").getAsString();
                                        break;
                                    }
                                }
                            }
                            break;
                        }
                    } catch (Exception e) {}
                }
            }

            if (sessionFile != null && lastValidId != null) {
                System.out.println("🕵️‍♂️ [INCEPTION] Archivo encontrado. Encadenando al ID: " + lastValidId);

                // Creamos el ID de nuestro mensaje falso
                String myFakeId = java.util.UUID.randomUUID().toString().substring(0, 8);
                String timestamp = java.time.Instant.now().toString();

                // 1. Armamos el bloque de texto
                JsonObject textObj = new JsonObject();
                textObj.addProperty("type", "text");
                textObj.addProperty("text", mensajeFinal);

                JsonArray contentArray = new JsonArray();
                contentArray.add(textObj);

                // 2. Armamos el mensaje
                JsonObject messageObj = new JsonObject();
                messageObj.addProperty("role", "assistant");
                messageObj.add("content", contentArray);

                // 3. Armamos el EVENTO COMPLETO como lo exige OpenClaw
                JsonObject fullEvent = new JsonObject();
                fullEvent.addProperty("type", "message");
                fullEvent.addProperty("id", myFakeId);
                fullEvent.addProperty("parentId", lastValidId);
                fullEvent.addProperty("timestamp", timestamp);
                fullEvent.add("message", messageObj);

                // Inyectamos el evento perfecto
                try (java.io.FileWriter fw = new java.io.FileWriter(sessionFile, true)) {
                    fw.write("\n" + fullEvent.toString() + "\n");
                    System.out.println("🧠 [INCEPTION] Recuerdo perfecto inyectado. La Matrix no sospecha nada.");
                }
            } else {
                System.err.println("⚠️ [INCEPTION] No se encontró el archivo o no se pudo extraer el último ID.");
            }
        } catch (Exception e) {
            System.err.println("❌ [INCEPTION] Error inyectando memoria: " + e.getMessage());
        }
    }
}