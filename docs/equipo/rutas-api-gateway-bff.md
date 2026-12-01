# Rutas HTTP — React → API Gateway → BFF

**EP3 (30-nov-2026).** El HTTP API publicado es `mesatech-ep3-api` (`v2khybjs2j`). La ruta es una sola: `ANY /{proxy+}`, integrada a `http://184.196.102.98:8080/{proxy}`. Cubre `/v1` y `/v2`. El Gateway no valida el JWT: lo revalida el BFF. El párrafo de más abajo que pide un JWT Authorizer en el Gateway es el criterio de la EP2 y no se usa en esta evaluación.

El front en desarrollo corre en `http://localhost:3000`. El 1-dic-2026 el CORS del Gateway quedó en ese origen, con headers `authorization` y `content-type`. La captura está en `docs/Evaluaciones/EP3/EP3 Entrega/Giannina/Evidencias/NIN-EP3-01-cors.jpg`.

Invoke URL, sin barra final: `https://v2khybjs2j.execute-api.us-east-1.amazonaws.com`.

Referencia para **Ninna** (HTTP API en AWS) y **Skarlet** (Axios). El front **no** arma URLs a microservicios: solo `${REACT_APP_API_BASE_URL}` + path (ver `frontend/src/authConfig.js` y `frontend/src/api/http.js`).

En **local**, `REACT_APP_API_BASE_URL=http://localhost:8080` (BFF directo).  
En **cloud**, la misma variable = **Invoke URL** del Gateway (sin barra final), con rutas proxy hacia el BFF EC2.

## Rutas que usa el React (MVP)

| Método | Path | Rol en BFF (app role Entra) | Origen en código |
| --- | --- | --- | --- |
| GET | `/api/usuario` | Token válido + scope | `App.js` |
| GET | `/v1/solicitudes/mias` | Cualquier autenticado | `App.js` |
| GET | `/v1/solicitudes/categorias` | Cualquier autenticado | `App.js` · copia local EP2 (exponer en HTTP API igual que `/v1/solicitudes/mias`) |
| POST | `/v1/solicitudes` | Cualquier autenticado | `FormCrearSolicitud` → `App.js` |
| GET | `/v1/solicitudes` | **Operador** o **Administrador** → si no, **403** | `App.js` (bandeja general) |
| PATCH | `/v1/solicitudes/{id}/estado` | **Operador** o **Administrador** → si no, **403** | `TablaSolicitudes` |
| GET | `/v1/catalogo` | Cualquier autenticado (formulario) | `App.js` |
| POST | `/v1/catalogo/categorias` | **Administrador** → si no, **403** | `PanelCatalogo` |
| PUT | `/v1/catalogo/categorias/{id}` | **Administrador** → si no, **403** | `PanelCatalogo` |
| DELETE | `/v1/catalogo/categorias/{id}` | **Administrador** → si no, **403** | `PanelCatalogo` |
| POST | `/v1/catalogo/prioridades` | **Administrador** → si no, **403** | `PanelCatalogo` |
| PUT | `/v1/catalogo/prioridades/{id}` | **Administrador** → si no, **403** | `PanelCatalogo` |
| DELETE | `/v1/catalogo/prioridades/{id}` | **Administrador** → si no, **403** | `PanelCatalogo` |
| GET | `/public/hola` | Público (pruebas) | No usado en React |

Versionamiento: el BFF expone también `GET /v2/solicitudes/mias` (EP1); el front MVP usa **v1**.

## Gateway (Ninna)

Por cada fila anterior (excepto `/public/**` si se prueba directo al BFF):

1. Ruta HTTP API con el **mismo path** (ej. `GET /v1/solicitudes/mias`).
2. Integración **HTTP** hacia el BFF (`http://<bff-privado-o-público-según-SG>:8080`).
3. **JWT Authorizer** con issuer/audience de Entra (Ari documenta IDs fuera de Git).
4. **CORS**: origen del React (`http://localhost:3000` + hosting del front), headers `Authorization`, `Content-Type`, métodos `GET, POST, PUT, PATCH, DELETE, OPTIONS`.

### Rutas catálogo CRUD (Nico — crear en HTTP API si faltan)

Integración HTTP al BFF `:8080`, mismo JWT Authorizer que el resto de negocio:

| Método | Path |
| --- | --- |
| PUT | `/v1/catalogo/categorias/{id}` |
| DELETE | `/v1/catalogo/categorias/{id}` |
| PUT | `/v1/catalogo/prioridades/{id}` |
| DELETE | `/v1/catalogo/prioridades/{id}` |

Path parameter `{id}` numérico (ID JPA). Sin estas rutas, editar/eliminar desde React devuelve **404** en Gateway aunque BFF/MS estén actualizados.

CloudShell — script bash: **no** uses la variable `PATH` para el path de la ruta (pisa `$PATH` del sistema y `aws` deja de existir). Usa `ROUTE_PATH` (ver comentario en [`guias/ninna-gateway-marca-versiones.md`](guias/ninna-gateway-marca-versiones.md) si se documenta el snippet).

No hace falta duplicar reglas de rol en Gateway: el **BFF** devuelve **403** según claim `roles`.

## Entra ID (Ari)

App roles en la API (claim `roles` en el access token):

| Rol sugerido en Azure | Valor normalizado en BFF |
| --- | --- |
| Cliente | `cliente` |
| Operador | `operador` |
| Administrador | `admin` |

Asignar usuarios de prueba antes de demo §11 (403 cliente vs bandeja general). Guía: [`guias/ari-identidad-azure.md`](guias/ari-identidad-azure.md).
