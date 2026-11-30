# Evidencias Giannina — EP3

Valores tomados de `../Ari/Inventario_AWS_EP3.md` (28-nov-2026).

| ID | Qué capturar | Estado |
| --- | --- | --- |
| NIN-EP3-01 | API Gateway creado / rutas | Documentado. API `mesatech-ep3-api`, ID `v2khybjs2j`. Ruta `ANY /{proxy+}` hacia `http://184.196.102.98:8080/{proxy}`. Cubre `/v1` y `/v2`. El JWT lo valida el BFF. Falta la captura de la consola. |
| NIN-EP3-02 | 401 sin JWT vía invoke URL | Pendiente. El 29-nov la invoke URL respondió 503 porque el BFF en A:8080 no estaba levantado. |
| NIN-EP3-03 | 200 con JWT en ruta protegida | Pendiente. Misma causa que NIN-EP3-02. |
| NIN-EP3-04 | Diagrama EP3 (Kafka + EIP) | Listo en `Diagrama-despliegue-EP3-source.html` y `Diagrama-despliegue-EP3.png`. EIP, IP privadas, endpoints RDS, API ID e invoke URL anotados. |
