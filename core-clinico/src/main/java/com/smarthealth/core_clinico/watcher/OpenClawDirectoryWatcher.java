package com.smarthealth.core_clinico.watcher;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.smarthealth.core_clinico.model.AlertaMedica;
import com.smarthealth.core_clinico.model.Paciente;
import com.smarthealth.core_clinico.repository.AlertaMedicaRepository;
import com.smarthealth.core_clinico.repository.PacienteRepository;
import com.smarthealth.core_clinico.service.TriageService;
import com.smarthealth.core_clinico.RespuestaTriajeIA;
import com.smarthealth.core_clinico.service.NotificacionWhatsAppService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class OpenClawDirectoryWatcher {
    private final Gson gson = new Gson();
    private final Map<String, Long> filePointers = new HashMap<>();

    private final TriageService triageService;
    private final AlertaMedicaRepository alertaRepository;
    private final NotificacionWhatsAppService notificacionService;
    private final PacienteRepository pacienteRepository;
    private final String sessionsDir;

    public OpenClawDirectoryWatcher(TriageService triageService,
                                    AlertaMedicaRepository alertaRepository,
                                    NotificacionWhatsAppService notificacionService,
                                    PacienteRepository pacienteRepository,
                                    @Value("${smarthealth.openclaw.sessions-dir:./runtime/openclaw/sessions}") String sessionsDir) {
        this.triageService = triageService;
        this.alertaRepository = alertaRepository;
        this.notificacionService = notificacionService;
        this.pacienteRepository = pacienteRepository;
        this.sessionsDir = sessionsDir;
    }

    @PostConstruct
    public void initWatcher() {
        Thread watcherThread = new Thread(() -> {
            try {
                WatchService watchService = FileSystems.getDefault().newWatchService();
                Path path = Paths.get(sessionsDir);
                if (!Files.exists(path)) {
                    Files.createDirectories(path);
                }

                path.register(watchService, StandardWatchEventKinds.ENTRY_CREATE, StandardWatchEventKinds.ENTRY_MODIFY);
                System.out.println("🩺 [WATCHER] Spring Boot vigilando sesiones en: " + sessionsDir);

                while (!Thread.currentThread().isInterrupted()) {
                    WatchKey key = watchService.take();
                    for (WatchEvent<?> event : key.pollEvents()) {
                        Path changedFile = (Path) event.context();
                        if (changedFile.toString().endsWith(".jsonl")) {
                            leerNuevasLineas(path.resolve(changedFile).toFile());
                        }
                    }
                    key.reset();
                }
            } catch (Exception e) {
                System.err.println("Error en el Watcher: " + e.getMessage());
            }
        });

        watcherThread.setDaemon(true);
        watcherThread.start();
    }

    private void leerNuevasLineas(File file) {
        String absolutePath = file.getAbsolutePath();
        long lastPointer = filePointers.getOrDefault(absolutePath, 0L);

        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            long currentLength = raf.length();
            if (currentLength < lastPointer) {
                lastPointer = 0;
            }

            raf.seek(lastPointer);
            String line;
            while ((line = raf.readLine()) != null) {
                line = new String(line.getBytes("ISO-8859-1"), "UTF-8");
                if (line.contains("REPORTE_CLINICO")) {
                    procesarAlerta(line);
                }
            }
            filePointers.put(absolutePath, raf.getFilePointer());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void procesarAlerta(String jsonlLine) {
        try {
            JsonObject logEntry = gson.fromJson(jsonlLine, JsonObject.class);
            String textoAsistente = extraerContenidoAsistente(logEntry);

            if (textoAsistente == null || !textoAsistente.contains("REPORTE_CLINICO")) return;

            String textoLimpioRegex = textoAsistente.replace("*", "");
            String nombre = extraerConRegex("Nombre:\\s*([^\\n]+)", textoLimpioRegex);
            String sintomaPaciente = extraerConRegex("S[íi]ntoma:\\s*([^\\n]+)", textoLimpioRegex);
            String telefono = extraerConRegex("Tel[ée]fono:\\s*([^\\n]+)", textoLimpioRegex);

            if (nombre == null || sintomaPaciente == null || telefono == null) return;

            String telefonoLimpio = telefono.trim();

            // 1. Manejo de Historial y Paciente
            Paciente paciente = pacienteRepository.findByNumeroWhatsapp(telefonoLimpio).orElse(null);
            String historialMedico = "Ninguno (Paciente de primera vez)";
            String fechaHoy = "[" + LocalDate.now().toString() + "] ";

            if (paciente != null) {
                historialMedico = paciente.getNivelGravedadPreliminar();
                paciente.setNivelGravedadPreliminar(historialMedico + " | " + fechaHoy + sintomaPaciente);
            } else {
                paciente = new Paciente();
                paciente.setNombre(nombre);
                paciente.setNumeroWhatsapp(telefonoLimpio);
                paciente.setFechaRegistro(java.time.LocalDateTime.now());
                paciente.setNivelGravedadPreliminar(fechaHoy + sintomaPaciente);
            }
            pacienteRepository.save(paciente);

            // 2. Procesamiento con IA
            System.out.println("🧠 [WATCHER] Solicitando triaje deductivo para: " + nombre);
            RespuestaTriajeIA evaluacion = triageService.procesarTriaje(sintomaPaciente, historialMedico);

            // 3. Guardado de Alerta con Estado PENDIENTE
            AlertaMedica nuevaAlerta = new AlertaMedica();
            nuevaAlerta.setTelefonoPaciente(telefonoLimpio);
            nuevaAlerta.setGravedad(evaluacion.gravedad());
            nuevaAlerta.setMensajeOriginal(evaluacion.reporte());

            // 🟢 MODIFICACIÓN: Estado a PENDIENTE para revisión manual
            nuevaAlerta.setEstado("PENDIENTE");

            alertaRepository.save(nuevaAlerta);

            System.out.println("✅ [WATCHER] Triaje guardado en PostgreSQL. Esperando revisión del especialista para: " + nombre);

            // ❌ ELIMINADO: Ya no se llama a notificacionService.enviarResolucion de forma automática.

        } catch (Exception e) {
            System.err.println("❌ Error procesando reporte: " + e.getMessage());
        }
    }

    private String extraerContenidoAsistente(JsonObject logEntry) {
        if (!logEntry.has("message")) return null;
        JsonObject messageObj = logEntry.getAsJsonObject("message");
        if (!"assistant".equals(messageObj.get("role").getAsString())) return null;

        JsonElement contentElement = messageObj.get("content");
        if (contentElement.isJsonArray()) {
            for (JsonElement item : contentElement.getAsJsonArray()) {
                JsonObject jsonObj = item.getAsJsonObject();
                if (jsonObj.has("text")) return jsonObj.get("text").getAsString();
            }
        } else if (contentElement.isJsonPrimitive()) {
            return contentElement.getAsString();
        }
        return null;
    }

    private String extraerConRegex(String patronRegex, String texto) {
        Pattern pattern = Pattern.compile(patronRegex, Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(texto);
        if (matcher.find()) {
            return matcher.group(1).replace("\"", "").trim();
        }
        return null;
    }
}
