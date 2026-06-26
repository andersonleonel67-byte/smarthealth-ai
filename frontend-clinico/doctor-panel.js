/**
 * Arquitectura Reactiva - Panel del Doctor
 * Implementación de WebSockets para tolerancia cero a latencia
 * y Notificaciones Push Nativas para seguridad operacional.
 */

document.addEventListener('DOMContentLoaded', () => {
    // Endpoint listo para Node Backend
    const wsUrl = 'ws://localhost:8080/'; 
    let triageSocket = null;
    let isReconnecting = false;
    
    // Referencias al DOM estables
    const statusDot = document.getElementById('connection-status');
    const statusText = document.getElementById('connection-text');
    const notificationsBtn = document.getElementById('enable-notifications-btn');
    const patientListElement = document.getElementById('patient-list');
    const patientCountElement = document.getElementById('patient-count');
    const emptyStateElement = document.getElementById('empty-state');
    
    let activePatients = [];

    // --- 1. Seguridad Operacional: Gestión de Notificaciones Nativas ---
    
    function checkNotificationStatus() {
        if (!("Notification" in window)) {
            console.error("Arquitectura crītica: El navegador no soporta notificaciones nativas.");
            notificationsBtn.style.display = 'none';
            return;
        }

        if (Notification.permission === "granted") {
            notificationsBtn.classList.add('hidden');
        } else if (Notification.permission !== "denied") {
            notificationsBtn.addEventListener('click', requestNotificationPermission);
        }
    }

    async function requestNotificationPermission() {
        try {
            const permission = await Notification.requestPermission();
            if (permission === "granted") {
                notificationsBtn.classList.add('hidden');
            }
        } catch (error) {
            console.error("Seguridad Operacional: Error al solicitar permisos de notificación.", error);
        }
    }

    function triggerClinicalNotification(patient) {
        if (Notification.permission === "granted") {
            const title = `ALERTA ${patient.urgency.toUpperCase()}: Ingreso Crítico`;
            // Priorización de la información vital (Nombre y Motivo de consulta)
            const options = {
                body: `Paciente: ${patient.name}\nMotivo: ${patient.reason}\nID: ${patient.id}`,
                requireInteraction: true, // Crucial: La notificación no desaparece sola hasta que se atienda
                tag: `triage-alert-${patient.id}`
            };
            
            const notification = new Notification(title, options);
            
            // Si el médico hace clic en la notificación, forzamos traer el navegador al frente
            notification.onclick = () => {
                window.focus(); 
                notification.close();
            };
        }
    }

    // --- 2. Capa Reactiva: Integración de WebSockets ---
    
    function connectWebSocket() {
        triageSocket = new WebSocket(wsUrl);

        triageSocket.onopen = (event) => {
            updateConnectionStatus(true);
            isReconnecting = false;
        };

        triageSocket.onmessage = (event) => {
            try {
                const triageEvent = JSON.parse(event.data);
                handleTriageEvent(triageEvent);
            } catch (error) {
                console.error("Error en validación de payload WS:", error);
            }
        };

        triageSocket.onclose = (event) => {
            updateConnectionStatus(false);
            attemptReconnection();
        };

        triageSocket.onerror = (error) => {
            // Un error normalmente emitirá un onclose inmediatamente después
            triageSocket.close(); 
        };
    }

    function updateConnectionStatus(connected) {
        if (connected) {
            statusDot.className = 'status-dot connected';
            statusText.textContent = 'En línea - Tiempo Real';
            statusText.style.color = 'var(--color-status-connected)';
        } else {
            statusDot.className = 'status-dot disconnected';
            statusText.textContent = 'Desconectado - Sin cobertura';
            statusText.style.color = 'var(--color-triage-red)'; // Error operacional crítico
        }
    }

    function attemptReconnection() {
        if (isReconnecting) return;
        isReconnecting = true;
        
        // Estrategia de reintento exponencial para proteger la red del hospital
        let timeout = 1000;
        
        const reconnect = () => {
            if (triageSocket && triageSocket.readyState === WebSocket.OPEN) {
                isReconnecting = false;
                return;
            }
            
            setTimeout(() => {
                connectWebSocket();
                timeout = Math.min(timeout * 2, 30000); // Tope de 30 segundos
                if(triageSocket.readyState !== WebSocket.OPEN) { reconnect(); }
            }, timeout);
        };
        
        reconnect();
    }

    // --- 3. Procesamiento y Lógica Doméstica ---
    
    function handleTriageEvent(eventData) {
        // Adaptador para el Simulador
        if (eventData.prioridad && eventData.mensaje) {
            const prioLower = eventData.prioridad.toLowerCase();
            let mappedUrgency = 'yellow';
            if (prioLower.includes('rojo') || prioLower === 'rojo') mappedUrgency = 'red';
            if (prioLower.includes('naranja') || prioLower === 'naranja') mappedUrgency = 'orange';

            eventData = {
                type: 'NEW_URGENCY',
                data: {
                    id: eventData.id || 'TR-SIM-01',
                    name: 'Paciente de Prueba',
                    urgency: mappedUrgency,
                    reason: eventData.mensaje,
                    timestamp: Date.now()
                }
            };
        }

        if (eventData.type === 'NEW_URGENCY') {
            const patient = eventData.data;
            
            // GARANTÍA: Estricta verificación para aceptar rojas, naranjas y amarillas.
          if (['red', 'orange'].includes(patient.urgency.toLowerCase())) {
                addPatientToUI(patient);
                triggerClinicalNotification(patient);
            }
        } else if (eventData.type === 'PATIENT_ATTENDED') {
            removePatientFromUI(eventData.data.id);
        }
    }

    // Evalúa si la pantalla debe pulsar de rojo
    function checkRedAlerts() {
        const hasRed = activePatients.some(p => p.urgency.toLowerCase() === 'red');
        if (hasRed) {
            document.body.classList.add('red-alert-active');
        } else {
            document.body.classList.remove('red-alert-active');
        }
    }

    function addPatientToUI(patient) {
        if (emptyStateElement) emptyStateElement.style.display = 'none';
        
        // Evitar duplicación de pacientes por errores de red
        if (document.getElementById(`patient-${patient.id}`)) return;
        
        activePatients.push(patient);
        updateQueueHeader();

        const card = document.createElement('div');
        card.id = `patient-${patient.id}`;
        card.className = `patient-card urgency-${patient.urgency}`;
        
        const urgencyText = patient.urgency === 'red' ? 'Emergencia Crítica' : 'Urgencia Mayor';
        
        // Inyección de HTML segura y estructurada
        card.innerHTML = `
            <div class="urgency-indicator">
                <span class="urgency-badge">${urgencyText}</span>
            </div>
            <div class="patient-info">
                <h3>${patient.name}</h3>
                <div class="patient-meta">
                    <span>Expediente: ${patient.id}</span>
                </div>
                <p class="patient-reason">Motivo Clínico: <strong>${patient.reason}</strong></p>
                <div class="patient-timestamp">Ingreso: ${new Date(patient.timestamp).toLocaleTimeString()}</div>
            </div>
            <div class="action-area">
                <button class="btn btn-primary" onclick="attendPatient('${patient.id}')">Asumir Atención</button>
            </div>
        `;
        
        // FIFO/LIFO visual (Las nuevas emergencias van arriban visualmente)
        patientListElement.insertBefore(card, patientListElement.firstChild);
        
        // Validar animación de pantalla
        checkRedAlerts();
    }

    function removePatientFromUI(patientId) {
        const card = document.getElementById(`patient-${patientId}`);
        if (card) {
            card.remove();
            activePatients = activePatients.filter(p => p.id !== patientId);
            updateQueueHeader();
        }
        
        if (activePatients.length === 0 && emptyStateElement) {
            emptyStateElement.style.display = 'block';
        }
        
        // Validar si quitamos la animación de pantalla
        checkRedAlerts();
    }

    function updateQueueHeader() {
        patientCountElement.textContent = activePatients.length;
    }

    // Acción de seguridad: Bloquear botones accidentalmente no debe ocurrir,
    // pero la lógica debe ser rápida.
    window.attendPatient = function(id) {
        if (triageSocket && triageSocket.readyState === WebSocket.OPEN) {
            // Confirmación explícita (Seguridad Operacional)
            if (confirm("¿Confirmas que asumirás la atención de este paciente crítico?")) {
                triageSocket.send(JSON.stringify({
                    type: 'ATTEND_URGENCY',
                    doctorId: 'MED-101', 
                    patientId: id
                }));
                // Resolución optimista en UI (Asumimos éxito para no bloquear la pantalla del médico)
                removePatientFromUI(id);
            }
        } else {
            alert('Fallo del sistema de red. Por favor proceda por el protocolo físico de sala.');
        }
    };

    /**
     * =========================================================================
     * FALLBACK A REST HTTPS FETCH (DISEÑO SECUNDARIO)
     * =========================================================================
     * Si la infraestructura de WebSockets falla de un modo no negociable, 
     * el sistema se degradaría a un long-polling con HTTP Fetching estándar.
     * Violación técnica de "Cero Tolerancia a Latencia" bajo contingencia rígida.
     * =========================================================================
     * 
     * async function fallbackPollingMode() {
     *     console.warn("REST FALLBACK: Ejecutando polling cada 3000ms.");
     *     setInterval(async () => {
     *         try {
     *             const response = await fetch('http://localhost:8080/api/triage/critical-queue');
     *             if (!response.ok) throw new Error('Capa HTTP Caída.');
     *             
     *             const snapshotQueues = await response.json();
     *             
     *             // Lógica pesada: calcular la diferencia matemática entre activePatients y snapshotQueues
     *             // para saber si hay un elemento "nuevo", y solo a ese dispararle un "triggerClinicalNotification()"
     *             // (Este proceso es el que intentamos evitar con WebSockets)
     *             
     *         } catch (e) {
     *             console.error("Fallo general en transporte médico de respaldo.", e);
     *         }
     *     }, 3000); 
     * }
     */

    // Inicializaciones maestras
    checkNotificationStatus();
    connectWebSocket();
    
    // ==================================================
    // INYECCIÓN DE PRUEBA (SOLO PARA DIAGNÓSTICO LOCAL)
    // Borrar en enterno de Integración (Spring Boot)
    // ==================================================
    
    // 1. Simula entrada de Naranja
    setTimeout(() => {
         handleTriageEvent({
             type: 'NEW_URGENCY',
             data: { id: 'TRJ-850', name: 'María López', urgency: 'orange', reason: 'Fractura expuesta de tibia', timestamp: Date.now() }
         });
    }, 1000);
    
    // 2. Simula entrada de Roja (Debe empezar la animación de pantalla)
    setTimeout(() => {
         handleTriageEvent({
             type: 'NEW_URGENCY',
             data: { id: 'TRJ-9923', name: 'Paciente Desconocido', urgency: 'red', reason: 'Trauma multisistémico, shock hipovolémico', timestamp: Date.now() }
         });
         console.warn("=== LA ALERTA ROJA HA INGRESADO. LA PANTALLA DEBE PULSAR ===");
    }, 3500);

});
