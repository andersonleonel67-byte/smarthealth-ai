const express = require('express');
const cors = require('cors');
const http = require('http'); // Necesario para unificar servidores
const { WebSocketServer } = require('ws');

const app = express();
const PORT = Number(process.env.PORT || 8080);
const corsOrigins = (process.env.CORS_ORIGIN || 'http://localhost:8080')
    .split(',')
    .map((origin) => origin.trim())
    .filter(Boolean);

// ============================================
// 1. CORS ULTRA TOLERANTE (Permite TODO)
// ============================================
// Al usar '*' permitimos que se conecte Live Server, archivos locales (file://), etc.
app.use(cors({ origin: corsOrigins.includes('*') ? '*' : corsOrigins }));
app.use(express.json());

// ============================================
// 2. ENDPOINT POST (/api/alertas)
// ============================================
app.post('/api/alertas', (req, res) => {
    const { id, prioridad, mensaje, nombre } = req.body;
    
    if (!id || !prioridad || !mensaje) {
        return res.status(400).json({ error: "Payload inválido. Requiere: { id, prioridad, mensaje }" });
    }

    const payloadValidado = { id, prioridad, mensaje, nombre: nombre || "Desconocido" };
    enviarAlertaEnTiempoReal(payloadValidado);
    res.status(200).json({ status: "success", message: "Alerta procesada y transmitida." });
});

// ============================================
// 3. SERVIDOR UNIFICADO (HTTP + WEBSOCKETS)
// ============================================
// Creamos el servidor HTTP base y le montamos encima Express y WebSockets
const server = http.createServer(app);
const wss = new WebSocketServer({ server });

wss.on('connection', (ws) => {
    console.log('[WS] 🟢 Nuevo cliente conectado (Recepción o Doctor)');

    ws.on('message', (message) => {
        try {
            const data = JSON.parse(message);
            console.log('[WS] 📩 Mensaje recibido desde el frontend:', data);

            // Si Recepción envía una derivación médica, la retransmitimos
            if (data.tipo === 'DERIVACION_MEDICA') {
                console.log(`[WS] 🚀 Derivando paciente #${data.id} al Panel Médico...`);
                enviarAlertaEnTiempoReal(data);
            }
        } catch (error) {
            console.error('[WS] ⚠️ Error procesando mensaje:', error);
        }
    });

    ws.on('close', () => {
        console.log('[WS] 🔴 Cliente desconectado');
    });
});

function enviarAlertaEnTiempoReal(data) {
    wss.clients.forEach((client) => {
        if (client.readyState === 1) { // 1 = WebSocket.OPEN
            client.send(JSON.stringify(data));
        }
    });
}

// ============================================
// 4. ARRANCAR EL SERVIDOR
// ============================================
server.listen(PORT, () => {
    console.log(`✅ Servidor UNIFICADO ejecutándose en http://localhost:${PORT}`);
    console.log(`✅ WebSocket listo para escuchar en ws://localhost:${PORT}`);
    console.log(`CORS permitido para: ${corsOrigins.join(', ')}`);
});