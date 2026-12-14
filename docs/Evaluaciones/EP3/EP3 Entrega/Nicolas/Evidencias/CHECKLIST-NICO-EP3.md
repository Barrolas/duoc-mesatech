# Evidencias Nico — EP3

| ID | Qué capturar | Criterio | Archivo generado |
| --- | --- | --- | --- |
| NIC3-K01 | Tópico prioridad, 3 particiones | Particiones | `NIC3-K01-topico-3-particiones.png` · `generado/NIC3-K01-topico-prioridad-*.txt` |
| NIC3-K02 | PUT prioridad → log producer + key | Producción Kafka | `NIC3-K02-productor-key.png` · `NIC3-K02-cucumber.png` |
| NIC3-K03 | JSON inválido → rechazo sin RDS | Validación DTO | `NIC3-K03-prueba-automatizada.png` · `NIC3-K03-contrato-invalido.png` · `NIC3-K03-cucumber.png` |
| NIC3-K04 | JSON válido mismo key → RDS | Services | `NIC3-K04-prueba-automatizada.png` · `NIC3-K04-contrato-valido.png` · `NIC3-K04-cucumber.png` |
| NIC3-K05 | Rabbit categoría EP2 operativo | Continuidad EP2 | `NIC3-K05-prueba-automatizada.png` · `NIC3-K05-cucumber.png` |
| NIC3-K06 | Misma key, offsets en misma partición (2 eventos) | Afinidad key | `NIC3-K06-prueba-automatizada.png` · `NIC3-K06-cucumber.png` |

**Extra:** `NIC3-K00-resumen-cucumber.png`, `generado/cucumber-nic3.html`, `generado/NIC3-mvn-test.log`

Regenerar todo:

```powershell
.\infra\scripts\nic3-capturas-playwright.ps1
```