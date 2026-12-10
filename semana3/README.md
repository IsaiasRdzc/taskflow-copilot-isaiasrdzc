# Proyecto final · Semana 3 · GitHub Copilot

**Alumno:** Orlando Rodríguez Couoh · **Usuario de GitHub:** IsaiasRdzc

## 1. Qué construí

| | Feature | Especificación |
|---|---|---|
| [x] | `GET /tasks/search?q=` — buscar tareas por título | [`specs/search.md`](../specs/search.md) |

La búsqueda recorta `q`, reutiliza `findByTitleContainingIgnoreCase` y ordena con `TaskOrders.POR_TITULO`. Devuelve `TaskResponse`; una consulta ausente o vacía recibe 400 con el mensaje uniforme. La ruta conserva la autenticación JWT existente.

## 2. El pull request

- **URL del PR (mergeado):** https://github.com/IsaiasRdzc/taskflow-copilot-isaiasrdzc/pull/5
- **Commit del merge en `main`:** `d49fd05 Merge pull request #5 from IsaiasRdzc/feature/search`
- **Comentarios de Copilot code review:** 1 comentario de revisión, comprobado, corregido y resuelto. El resumen del review no se cuenta como otro comentario.
- Merge mediante **Merge pull request**, sin squash.

## 3. Cómo lo hice

| Paso | Qué hice | Evidencia |
|---|---|---|
| Rama y spec | Creé `feature/search` y copié `specs/search.md` | Commit `a078caf` |
| Implementación | `copilot -p "/crear-endpoint-taskflow …"` con `gpt-6-luna` | [sesion-implementacion.md](sesion-implementacion.md), línea `Skill "crear-endpoint-taskflow" loaded successfully` |
| Revisión | Agente `revisor` sobre el diff | [revision.md](revision.md): `Veredicto: APROBADO` |
| Tests | `mvn test` en `main` después del merge | `Tests run: 83, Failures: 0, Errors: 0, Skipped: 0` y `BUILD SUCCESS` |
| Comprobación REST | Integré `casos-search.ps1` en `verificar.ps1` desde VS Code | Sección 5 y commit `10688f2` |
| Code review | Solicité Copilot en el PR, comprobé el comentario y lo corrigió la CLI | [code-review.md](code-review.md), commit `15277df` y el hilo del PR |

La entrada del viernes tenía 77 tests; la del sábado y el resultado final tienen 83. Frente al `main` anterior al merge, los dos tests de búsqueda son clases nuevas y ningún test preexistente fue modificado. PF-4 se omitió según la condición expresa de la guía: el veredicto era APROBADO.

## 4. Qué hizo el agente y qué corregí yo

| # | Qué hizo mal el agente (archivo) | Quién lo detectó | Cómo quedó corregido |
|---|---|---|---|
| 1 | La comprobación REST de `q=zzz` en `casos-search.ps1` solo comparaba ids vacíos y podía aceptar `{}` o `[{}]`. El archivo provenía del material oficial. | Copilot code review, comentario Medium en líneas 37–38 | Se comprobó el hallazgo y Copilot CLI cambió el caso para inspeccionar el JSON original y exigir HTTP 200 y array vacío. Commit `15277df`. |
| 2 | El primer arreglo de `casos-search.ps1` utilizó `-StatusCodeVariable` con `Invoke-WebRequest`, que no admite ese parámetro. | Ejecución real de `verificar.ps1`: 1 de 14 con FALLA | Se agregó el diagnóstico a `code-review.md` y un segundo prompt acotado obtuvo `StatusCode` y `Content` del objeto de respuesta. Se repitieron Maven y REST: 83 tests y 14/14 OK. Commit `15277df`. |

El revisor no pidió correcciones: sugirió ampliar la cobertura HTTP para mayúsculas, ausencia de coincidencias, espacios y falta de token. Esos casos quedaron comprobados por el verificador REST. No se identificaron comentarios falsos de Copilot en este PR.

La condición final acepta `[]` y arrays vacíos con espacios, y rechaza `{}` y `[{}]`. Se comprobó también la sintaxis PowerShell. Las ediciones de producción las hizo Copilot CLI; la integración de la línea del verificador y la transcripción inicial del comentario se hicieron en VS Code. No se usaron Commit suggestion ni Fix batch with Copilot.

**Lo que el agente hizo bien a la primera:** la implementación de producción respetó la ruta, la validación, el repositorio, el comparador y el mapper existentes. Creó dos clases de test nuevas sin cambiar las anteriores.

## 5. Comprobaciones REST

Salida completa en `main`, después del merge:

```text
Repositorio: C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc
URL de la app: http://127.0.0.1:8080
Empaquetando con Maven (mvn -q package -DskipTests), tarda unos segundos...
App arrancando (PID 10448). Esperando a que /info responda...
App lista en 17 s.
[OK]    GET /tasks/overdue devuelve solo la tarea 7
[OK]    GET /tasks/unassigned devuelve las tareas 4 y 6
[OK]    GET /projects/1/summary
[OK]    GET /projects/2/summary
[OK]    GET /projects/3/summary
[OK]    GET /projects/99/summary responde 404
[OK]    GET /projects/1/summary sin token responde 401
[OK]    GET /tasks/search?q=api devuelve 9 y 5, en ese orden
[OK]    GET /tasks/search?q=API devuelve lo mismo (no distingue mayúsculas)
[OK]    GET /tasks/search?q=zzz devuelve 200 con []
[OK]    GET /tasks/search?q=(espacios) responde 400 con el mensaje de la spec
[OK]    GET /tasks/search sin q responde 400 con el mensaje de la spec
[OK]    GET /tasks/search sin token responde 401
App detenida (PID 10448).
[OK]    App apagada: el puerto 8080 ya no responde
RESULTADO: 14/14 OK
```

## 6. Créditos de la semana

| Qué | AI credits |
|---|---|
| Usados en diciembre según github.com, consultado el 10/12/2026 | 258 mostrados en el indicador; 257,80 al sumar el desglose |
| Implementación con la skill, PF-2 | 1,01 |
| Revisión del revisor, PF-3 | 0,36 |
| Correcciones PF-4 | 0; no aplicaba por veredicto APROBADO |
| Correcciones PF-6, primer y segundo intento | 0,57 + 0,29 = 0,86 |
| Total de prompts CLI del proyecto final | 2,23 |

Fuente mensual: https://github.com/settings/billing, sección AI usage para diciembre de 2026. Desglose observado: GPT-6 Luna 18,33 y Code Review model 239,47; sin créditos adicionales fuera de los incluidos. El total mensual incluye otros usos y revisiones; no representa el coste aislado de este PR. La revisión de GitHub no aparece como un AI Credits individual en la CLI.

Los importes de los prompts se guardaron al terminar cada sesión en [creditos.txt](creditos.txt), incluyendo ambos intentos de corrección.
