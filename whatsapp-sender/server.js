const express = require('express');
const { Client, LocalAuth } = require('whatsapp-web.js');
const qrcode = require('qrcode-terminal');

const app = express();
const PORT = Number(process.env.PORT || 3000);
const WA_CLIENT_ID = process.env.WA_CLIENT_ID || 'smarthealth-local';
app.use(express.json()); // Para poder leer los JSON que manda Spring Boot

// Inicializamos el cliente de WhatsApp con guardado de sesión local
const client = new Client({
    authStrategy: new LocalAuth({ clientId: WA_CLIENT_ID }),
    puppeteer: {
        args: ['--no-sandbox', '--disable-setuid-sandbox'] // Argumentos de seguridad para Linux
    }
});

// 1. Mostrar el QR en la terminal cuando lo pida
client.on('qr', (qr) => {
    console.log('📱 Escanea este código QR con tu WhatsApp:');
    qrcode.generate(qr, { small: true });
});

// 2. Avisar cuando la sesión esté lista
client.on('ready', () => {
    console.log('✅ ¡WhatsApp Web está conectado y listo para disparar!');
});

// 3. Si hay error de autenticación
client.on('auth_failure', msg => {
    console.error('❌ Fallo en la autenticación de WhatsApp:', msg);
});

// ==========================================
// RUTA HTTP PARA ESCUCHAR A SPRING BOOT
// ==========================================
app.post('/enviar-mensaje', async (req, res) => {
    const { telefono, mensaje } = req.body;

    if (!telefono || !mensaje) {
        return res.status(400).json({ error: "Falta el teléfono o el mensaje" });
    }

    try {
        console.log(`\n🔔 Recibida orden de Spring Boot para: ${telefono}`);
        
        // A WhatsApp Web le gusta el formato: 5216741015812@c.us (sin el +)
        const numeroLimpio = telefono.replace('+', '').trim();
        const chatId = `${numeroLimpio}@c.us`;

        // Disparamos el mensaje
        await client.sendMessage(chatId, mensaje);
        console.log(`🚀 Mensaje enviado exitosamente a ${telefono}`);

        res.status(200).json({ success: true, message: "Mensaje entregado a WhatsApp" });

    } catch (error) {
        console.error(`❌ Error enviando mensaje a ${telefono}:`, error);
        res.status(500).json({ error: "Error interno enviando el mensaje" });
    }
});

// Encendemos el cliente de WhatsApp
client.initialize();

app.listen(PORT, () => {
    console.log(`🌐 Servidor Node.js escuchando a Spring Boot en el puerto ${PORT}...`);
});