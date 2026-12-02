# Giannina — EP3 Gateway, contratos y documentación

**Backlog:** [`BACKLOG.md`](BACKLOG.md)  
**Contratos JSON (6 archivos):** [`contratos-json/README.md`](contratos-json/README.md)  
**Implementación Java (equipo):** [`../equipo/INSTRUCCIONES-REFACTOR-KAFKA.md`](../equipo/INSTRUCCIONES-REFACTOR-KAFKA.md)  
**Eventos:** [`Contrato-eventos-EP3.md`](Contrato-eventos-EP3.md)  
**Diagrama EP3:** [`Diagrama-despliegue-EP3-source.html`](Diagrama-despliegue-EP3-source.html) · raster [`Diagrama-despliegue-EP3.png`](Diagrama-despliegue-EP3.png). Mismo formato que la EP2. EIP, IP privadas e invoke URL salen del inventario de Ari (28-nov-2026).  
**Presentación:** `entregables/presentacion-ep3/index.html` (láminas 15 y 16 son el bloque EP3)  
**Arranque:** [`INSTRUCCIONES-ARRANQUE-EP3.md`](INSTRUCCIONES-ARRANQUE-EP3.md)  
**Evidencias:** [`Evidencias/CHECKLIST-GIANNINA.md`](Evidencias/CHECKLIST-GIANNINA.md)  
**Acuerdos arquitectura:** [`../ARQUITECTURA-ACUERDOS.md`](../ARQUITECTURA-ACUERDOS.md)

**Gateway (consola 1-dic-2026):** API ID `v2khybjs2j`. Invoke URL `https://v2khybjs2j.execute-api.us-east-1.amazonaws.com`. Ruta `ANY /{proxy+}` sin autorizador, integrada a `http://184.196.102.98:8080/{proxy}`. CORS en `http://localhost:3000`. El JWT lo valida el BFF. Capturas en [`Evidencias/`](Evidencias/CHECKLIST-GIANNINA.md).

**Pruebas por la invoke URL (1-dic-2026):** con el BFF en la EC2 A puerto 8080, `GET /v1/solicitudes` respondió **401** sin token y **200** con token de Administrador. Un token sin rol de Operador o Administrador respondió **403**. Capturas `Evidencias/NIN-EP3-02-401-sin-token.jpg` y `Evidencias/NIN-EP3-03-200-con-token.jpg`. El 29-nov esa URL respondía 503.
