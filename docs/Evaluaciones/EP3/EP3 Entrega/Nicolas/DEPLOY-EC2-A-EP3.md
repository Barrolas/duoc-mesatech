# Despliegue EC2 A — BFF + Catálogo (petición Skarlett C1–C3)

**EIP SSH:** `184.196.102.98`  
**Gateway:** `https://v2khybjs2j.execute-api.us-east-1.amazonaws.com`  
**503 en Gateway** = nada escuchando en **8080** (BFF) o integración mal apuntada.

## Qué hay que tener en la A

| Proceso | Puerto | JAR |
| --- | --- | --- |
| `ms-catalogo` | 8082 | `ms-catalogo.jar` |
| BFF | 8080 | `bff.jar` |

Orden de arranque: **catálogo primero**, luego **BFF** (`MS_CATALOGO_URL=http://127.0.0.1:8082`).

## Variables (inventario Ari / chat)

| Variable | Valor típico EC2 A |
| --- | --- |
| `KAFKA_BOOTSTRAP_SERVERS` | `172.31.19.10:9092` |
| `RABBITMQ_HOST` | `172.31.18.133` |
| `CATALOGO_DATASOURCE_URL` | endpoint RDS catálogo (Ari) |
| `MS_SOLICITUDES_URL` (solo BFF) | `http://<IP_PRIVADA_B>:8081` |

Plantilla sin secretos: [`../../../../infra/ec2/env.ec2-a-ep3.example`](../../../../infra/ec2/env.ec2-a-ep3.example).

Archivos locales (gitignored):

- `infra/ec2/ms-catalogo.env`
- `infra/ec2/bff.env` (nuevo; copiar Entra + URL a Solicitudes en B)

## Pasos en tu PC

1. Rama con Kafka catálogo mergeada o `feature/nico-ep3-kafka`.
2. `.\infra\scripts\build-jars.ps1`
3. Completar `ms-catalogo.env` (EP2 + `KAFKA_*`) y crear `bff.env`.
4. `.\infra\scripts\deploy-ec2-a-ep3.ps1 -PemPath "...\mesatech-ep2.pem"`
5. Avisar a Skarlett: probar C1–C3 con Entra.

## Smoke test rápido

```bash
ssh -i mesatech-ep2.pem ubuntu@184.196.102.98
curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1:8082/v1/catalogo   # 401 sin JWT OK
curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1:8080/public/hola # 200
```

## Si el Gateway sigue en 503

- Giannina: integración HTTP debe ir a `http://184.196.102.98:8080` (o privada si usa VPC link).
- SG EC2 A: entrada **8080** desde API Gateway / Internet según arquitectura del curso.
- Log BFF: `~/apps/bff.log` en la instancia.