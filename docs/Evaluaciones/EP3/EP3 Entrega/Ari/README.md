# Ari — EP3 Infraestructura AWS

**Cuenta:** AWS Academy Learner Lab, la **misma cuenta de la EP2 reutilizada** (decisión del 2026-11-27 por créditos restantes). ID `4329-7071-7799`, región `us-east-1`.

**Estado (2026-12-01, America/Santiago):** infraestructura lista (4 EC2 con EIP, 2 RDS, Rabbit, Kafka y API Gateway). En la EC2 A quedaron el BFF en el puerto 8080 y Catálogo en el 8082, con Kafka en `172.31.19.10:9092`. La invoke URL respondió **401** sin token y **200** con token de Administrador. El lag (ARI3-L01) ya está medido y el resumen se envió a Giannina para el informe.

## Documentos

| Documento | Para qué |
| --- | --- |
| [`BACKLOG.md`](BACKLOG.md) | Tareas A0–A8 y pendientes |
| [`Inventario_AWS_EP3.md`](Inventario_AWS_EP3.md) | Única fuente de verdad de IP, EIP, RDS, brokers y Gateway |
| [`Evidencias/CHECKLIST-ARI.md`](Evidencias/CHECKLIST-ARI.md) | Checklist de capturas |
| [`Evidencias/Evidencia EP3 - Ari.docx`](Evidencias/Evidencia%20EP3%20-%20Ari.docx) | Capturas |
| [`defensa/DEFENSA-ARI.md`](defensa/DEFENSA-ARI.md) | Parte de Ari en la defensa del 14-dic-2026, con el índice de evidencias |

**Dependen de este inventario:** Nico (EC2 A, RDS catálogo, privadas Rabbit/Kafka), Skarlett (EC2 B, RDS solicitudes) y Giannina (EIP + invoke URL del Gateway).

## Pendientes de Ari

- Mañana, antes de la defensa: prender el Learner Lab y volver a arrancar el BFF y Catálogo en A. No tienen systemd. Rabbit, Kafka y Solicitudes vuelven solos.
- Decir en la defensa: key → partición → offset, y por qué Kafka y Rabbit se anuncian con la IP privada.
- Opcional: revisar el PR #22 de Skarlett.
