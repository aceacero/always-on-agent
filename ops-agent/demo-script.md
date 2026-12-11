# Guion demo — Always-On Ops Agent (2:00)

**Formato:** vídeo grabado con voz en off. La Routine ya se ha ejecutado antes de grabar,
así que no hay esperas en pantalla.

**Antes de grabar:** pestañas preparadas — (1) carpeta `issues/` en GitHub, (2) la Routine
en Claude Code, (3) el PR que abrió el agente (pestañas *Conversation* y *Files changed*).

---

### 0:00–0:15 · El problema
**Pantalla:** `issues/` en GitHub, 5 incidencias abiertas: `severity: null`, `assignee: null`.
**Voz:** "Son las 7:35 de la mañana. Hay cinco incidencias abiertas, ninguna triada, y el CTO
de nuestro mayor cliente tiene una llamada en 25 minutos. Nadie de guardia las ha mirado."

### 0:15–0:30 · El agente
**Pantalla:** la Routine (prompt + programación cada hora) y `CLAUDE.md` deslizándose.
**Voz:** "Nuestro agente corre solo, cada hora, en la nube. Sigue los runbooks del equipo,
cruza cada incidencia con los deploys y deja todo listo para que un humano decida en 30 segundos."

### 0:30–1:05 · El hallazgo estrella
**Pantalla:** el PR → TL;DR del informe. Zoom a la tabla de incidentes.
**Voz:** "Lo primero que ve: dos incidencias que parecen distintas — un NullPointerException
en pagos y 'Acme no puede pagar' — son la misma. El deploy de guest checkout trajo un bug en la
línea 142, y esta mañana un feature flag activó guest checkout para la cohorte de Acme.
Mitigación inmediata: apagar el flag. Prioridad P1, avisar a payments-oncall y al CSM."

### 1:05–1:30 · Arregla, no solo diagnostica
**Pantalla:** *Files changed*: null-check en `PaymentService.java:142`, `DB_POOL_SIZE` de 30 a 60,
y los JSON de las issues con severidad, labels y comentario.
**Voz:** "No se queda en el diagnóstico: escribe el hotfix que indica el runbook, sube el pool
de conexiones de auth y actualiza el tracker. Pero no mergea nada: abre un PR y deja claro qué
tiene que decidir un humano: el rollback del flag, el aviso al cliente."

### 1:30–1:50 · No se deja engañar
**Pantalla:** sección "Not incidents / ruled out" del informe.
**Voz:** "Y sabe lo que no tiene que tocar. El deploy de auth parece sospechoso, pero es
posterior a los 502: descartado. El runbook de subidas lentas apunta al TTL de las URLs firmadas,
pero el problema empezó antes de ese deploy, así que no toca nada y lo marca como baja confianza.
Y la petición de batch jobs no es un incidente: al backlog, sin despertar a nadie."

### 1:50–2:00 · Cierre
**Pantalla:** el PR con el comentario del agente + logo/título del equipo.
**Voz:** "Cinco incidencias, triadas en dos minutos, con evidencia y un fix listo para aprobar.
Un compañero de guardia que nunca duerme."

---

**Consejos de grabación:** grabar a 1080p con zoom del navegador al 125%; cortar en lugar de
hacer scroll largo; los números grandes (P1, línea 142, 30→60) resaltados en edición.
Ajustar el texto de la voz a lo que haya escrito el agente en la ejecución real.
