# Copilot CLI Session

> [!NOTE]
> - **Session ID:** `a66d55e5-794d-41a3-91ba-66460e2e3a73`  
> - **Started:** 10/12/2026, 3:27:10 p.m.  
> - **Duration:** 30s  
> - **Exported:** 10/12/2026, 3:27:41 p.m.  

---

<sub>10s</sub>

### User

Revisa semana3/proyecto-final.diff contra la especificación specs/search.md.

---

<sub>12s</sub>

### `glob`

**semana3/proyecto-final.diff**

`"semana3/proyecto-final.diff"`

```
.\semana3\proyecto-final.diff

[cost: 0% used · $0.30 left]
```


---

<sub>12s</sub>

### `glob`

**specs/search.md**

`"specs/search.md"`

```
.\specs\search.md

[cost: 0% used · $0.30 left]
```


---

<sub>12s</sub>

### `rg`

**.**

`"." in proyecto-final.diff (semana3)`

```
semana3\proyecto-final.diff

[cost: 0% used · $0.30 left]
```


---

<sub>13s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\semana3\\proyecto-final.diff.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\semana3\proyecto-final.diff`

<details>
<summary>196 lines</summary>

```diff
diff --git a/src/main/java/com/taskflow/controller/TaskController.java b/src/main/java/com/taskflow/controller/TaskController.java
index 3e8e5e9..7864c9d 100644
--- a/src/main/java/com/taskflow/controller/TaskController.java
+++ b/src/main/java/com/taskflow/controller/TaskController.java
@@ -72,6 +72,15 @@ public class TaskController {
         return tareas.stream().map(TaskMapper::aResponse).toList();
     }
 
+    /** GET /tasks/search — busca por fragmento de título y devuelve los resultados ordenados. */
+    @Operation(summary = "Busca tareas por título",
+            description = "Busca en todos los proyectos por un fragmento del título, sin distinguir mayúsculas.")
+    @GetMapping("/tasks/search")
+    public List<TaskResponse> searchTasks(@RequestParam(name = "q", required = false) String q)
+            throws TaskValidationException {
+        return taskService.buscarPorTitulo(q).stream().map(TaskMapper::aResponse).toList();
+    }
+
     /** GET /tasks/overdue — tareas vencidas ordenadas por fecha de vencimiento ascendente. */
     @Operation(summary = "Lista tareas vencidas",
             description = "Devuelve las tareas vencidas en orden de fecha de vencimiento.")
diff --git a/src/main/java/com/taskflow/service/TaskService.java b/src/main/java/com/taskflow/service/TaskService.java
index c1371f6..18cb959 100644
--- a/src/main/java/com/taskflow/service/TaskService.java
+++ b/src/main/java/com/taskflow/service/TaskService.java
@@ -104,6 +104,17 @@ public class TaskService {
                 .toList();
     }
 
+    /** Busca por fragmento de título, sin distinguir mayúsculas y ordenada alfabéticamente. */
+    public List<Task> buscarPorTitulo(String q) throws TaskValidationException {
+        String consulta = q == null ? "" : q.strip();
+        if (consulta.isEmpty()) {
+            throw new TaskValidationException("El parámetro 'q' es obligatorio.");
+        }
+        return repository.findByTitleContainingIgnoreCase(consulta).stream()
+                .sorted(TaskOrders.POR_TITULO)
+                .toList();
+    }
+
     /** Lista solo las tareas vencidas, ordenadas por fecha de vencimiento ascendente. */
     public List<Task> vencidas() {
         return repository.findAll().stream()
diff --git a/src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java b/src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java
new file mode 100644
index 0000000..537f4c4
--- /dev/null
+++ b/src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java
@@ -0,0 +1,74 @@
+package com.taskflow.slice;
+
+import com.taskflow.controller.TaskController;
+import com.taskflow.exception.TaskValidationException;
+import com.taskflow.model.Priority;
+import com.taskflow.model.Task;
+import com.taskflow.model.TaskStatus;
+import com.taskflow.security.JwtAuthenticationFilter;
+import com.taskflow.service.ProjectService;
+import com.taskflow.service.TaskService;
+import org.junit.jupiter.api.Test;
+import org.springframework.beans.factory.annotation.Autowired;
+import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
+import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
+import org.springframework.test.context.bean.override.mockito.MockitoBean;
+import org.springframework.test.web.servlet.MockMvc;
+
+import java.util.List;
+
+import static org.mockito.Mockito.when;
+import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
+
+/** Slice web de GET /tasks/search: contrato HTTP de la búsqueda. */
+@WebMvcTest(TaskController.class)
+@AutoConfigureMockMvc(addFilters = false)
+class BusquedaTareasControllerTest {
+
+    @Autowired
+    private MockMvc mockMvc;
+
+    @MockitoBean
+    private TaskService taskService;
+
+    @MockitoBean
+    private ProjectService projectService;
+
+    @MockitoBean
+    private JwtAuthenticationFilter jwtAuthenticationFilter;
+
+    @Test
+    void buscarTareas_conCoincidencias_devuelve200ConIdsYTitulosEnOrden() throws Exception {
+        when(taskService.buscarPorTitulo("api")).thenReturn(List.of(
+                tarea(9L, "Documentar la API con Swagger"),
+                tarea(5L, "Optimizar consultas de la API")));
+
+        mockMvc.perform(get("/tasks/search").param("q", "api"))
+                .andExpect(status().isOk())
+                .andExpect(jsonPath("$.length()").value(2))
+                .andExpect(jsonPath("$[0].id").value(9))
+                .andExpect(jsonPath("$[0].title").value("Documentar la API con Swagger"))
+                .andExpect(jsonPath("$[1].id").value(5))
+                .andExpect(jsonPath("$[1].title").value("Optimizar consultas de la API"));
+    }
+
+    @Test
+    void buscarTareas_sinParametroQ_devuelve400ConMensajeUniforme() throws Exception {
+        when(taskService.buscarPorTitulo(null))
+                .thenThrow(new TaskValidationException("El parámetro 'q' es obligatorio."));
+
+        mockMvc.perform(get("/tasks/search"))
+                .andExpect(status().isBadRequest())
+                .andExpect(jsonPath("$.message").value("El parámetro 'q' es obligatorio."));
+    }
+
+    private Task tarea(Long id, String titulo) {
+        try {
+            return new Task(id, titulo, "desc", TaskStatus.TODO, Priority.MED, 1L, null, null);
+        } catch (TaskValidationException e) {
+            throw new IllegalStateException("dato de prueba inválido", e);
+        }
+    }
+}
diff --git a/src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java b/src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java
new file mode 100644
index 0000000..f2b68dc
--- /dev/null
+++ b/src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java
@@ -0,0 +1,69 @@
+package com.taskflow.unit;
+
+import com.taskflow.exception.TaskValidationException;
+import com.taskflow.model.Priority;
+import com.taskflow.model.Task;
+import com.taskflow.model.TaskStatus;
+import com.taskflow.repository.TaskRepository;
+import com.taskflow.service.TaskService;
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.extension.ExtendWith;
+import org.mockito.InjectMocks;
+import org.mockito.Mock;
+import org.mockito.junit.jupiter.MockitoExtension;
+
+import java.util.List;
+
+import static org.junit.jupiter.api.Assertions.assertEquals;
+import static org.junit.jupiter.api.Assertions.assertThrows;
+import static org.mockito.ArgumentMatchers.anyString;
+import static org.mockito.Mockito.never;
+import static org.mockito.Mockito.verify;
+import static org.mockito.Mockito.when;
+
+/** Unit de la búsqueda de tareas: repositorio mockeado y entidades reales. */
+@ExtendWith(MockitoExtension.class)
+class BusquedaTareasServiceTest {
+
+    @Mock
+    private TaskRepository repository;
+
+    @InjectMocks
+    private TaskService service;
+
+    @Test
+    void buscarPorTitulo_resultadosNoAlfabeticos_devuelveOrdenados() throws TaskValidationException {
+        Task zulu = tarea(1L, "Zulu API guide");
+        Task alpha = tarea(2L, "Alpha api guide");
+        when(repository.findByTitleContainingIgnoreCase("api")).thenReturn(List.of(zulu, alpha));
+
+        assertEquals(List.of(alpha, zulu), service.buscarPorTitulo("api"));
+    }
+
+    @Test
+    void buscarPorTitulo_recortaConsulta_antesDeConsultarRepositorio() throws TaskValidationException {
+        when(repository.findByTitleContainingIgnoreCase("api")).thenReturn(List.of());
+
+        service.buscarPorTitulo("  api ");
+
+        verify(repository).findByTitleContainingIgnoreCase("api");
+    }
+
+    @Test
+    void buscarPorTitulo_consultaNula_lanzaValidacionYSinConsultarRepositorio() {
+        assertThrows(TaskValidationException.class, () -> service.buscarPorTitulo(null));
+
+        verify(repository, never()).findByTitleContainingIgnoreCase(anyString());
+    }
+
+    @Test
+    void buscarPorTitulo_consultaVaciaTrasRecortar_lanzaValidacionYSinConsultarRepositorio() {
+        assertThrows(TaskValidationException.class, () -> service.buscarPorTitulo("   "));
+
+        verify(repository, never()).findByTitleContainingIgnoreCase(anyString());
+    }
+
+    private Task tarea(Long id, String titulo) throws TaskValidationException {
+        return new Task(id, titulo, "desc", TaskStatus.TODO, Priority.MED, 1L, null, null);
+    }
+}


[cost: 0% used · $0.30 left]
```

</details>


---

<sub>13s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\specs\\search.md.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\specs\search.md`

<details>
<summary>70 lines</summary>

````
# Especificación — `GET /tasks/search?q=`

## Qué

Un endpoint que busca tareas por su título, en todos los proyectos, para encontrar una tarea sin
recorrer la lista completa. «api» encuentra «Documentar la API con Swagger».

```
GET /tasks/search?q=api
Authorization: Bearer <token>
```

## Reglas

1. Coincide toda tarea cuyo `title` **contiene** `q`, sin distinguir mayúsculas de minúsculas. La
   consulta ya existe en el repositorio: `TaskRepository.findByTitleContainingIgnoreCase(String)`.
   Úsala; no escribas SQL, `@Query` ni un filtro sobre `findAll()`.
2. Antes de buscar, `q` se recorta con `strip()`: `"  api "` busca `"api"`.
3. `q` es obligatorio. Si falta, o si después de recortarlo queda vacío, responde **`400`** con el
   `ErrorResponse` uniforme de siempre y el mensaje `El parámetro 'q' es obligatorio.`. Para eso el
   servicio lanza `TaskValidationException`, que el `GlobalExceptionHandler` ya convierte en 400.
4. Orden: alfabético por título, con el comparador que ya existe, `TaskOrders.POR_TITULO`.
5. Respuesta: `200` con una lista de `TaskResponse` (el mismo DTO que `GET /tasks`, con el mapper que
   ya existe, `TaskMapper.aResponse`). Si nada coincide, `200` con `[]`.
6. Seguridad: igual que el resto de `/tasks` (sin token → `401`). No cambies `SecurityConfig`.

## Dónde

- **Sin DTO ni mapper nuevos**: la respuesta es una lista del `TaskResponse` que ya existe.
- Método nuevo en `TaskService`:
  `public List<Task> buscarPorTitulo(String q) throws TaskValidationException`.
- Endpoint nuevo en `TaskController`: `@GetMapping("/tasks/search")`, con
  `@RequestParam(name = "q", required = false) String q`. El `required = false` es a propósito: así
  el «falta `q`» llega al servicio y sale con el mismo 400 uniforme que el «`q` vacío».
- Hoy `GET /tasks/search` responde `400` con «El parámetro 'id' tiene un valor ilegible»: lo atrapa
  `GET /tasks/{id}`. Con el endpoint nuevo, Spring prefiere la ruta literal `/tasks/search` sin
  importar en qué orden declares los métodos. No escribas un comentario que diga lo contrario.

> **Por qué no se reutiliza `ReportService.buscarPorTitulo`**, que hace casi lo mismo: habría que
> inyectar `ReportService` en `TaskController`, y el slice `TaskControllerTest` (que no puedes tocar)
> dejaría de arrancar. Medido: sus 10 tests fallan con `No qualifying bean of type
> 'com.taskflow.service.ReportService'`. Es la regla «no agregues dependencias nuevas al constructor
> de un controller que ya existe» de la skill `crear-endpoint-taskflow`.

## Tests que deben existir al terminar

Los dos en **clases nuevas** (las que ya existen no se tocan):

- **Unit** `src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java`, con
  `@Mock TaskRepository` e `@InjectMocks TaskService`:
  - el repositorio devuelve dos tareas en orden **no** alfabético y el servicio las regresa ordenadas
    por título (el test falla si quitas el orden);
  - `"  api "` llama al repositorio con `"api"` (`verify`);
  - `null` y `"   "` lanzan `TaskValidationException` y el repositorio **nunca** se llama.
- **Slice** `src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java`, con
  `@WebMvcTest(TaskController.class)`, `@AutoConfigureMockMvc(addFilters = false)` y `@MockitoBean`
  de `TaskService`, `ProjectService` (el constructor de `TaskController` recibe los dos) y
  `JwtAuthenticationFilter`:
  - `GET /tasks/search?q=api` → `200` y el JSON trae los ids y títulos que devolvió el servicio, en
    ese orden;
  - `GET /tasks/search` sin `q`, con el servicio lanzando `TaskValidationException` → `400` y
    `$.message` = `El parámetro 'q' es obligatorio.`.

## Resultado esperado con la semilla

Con la app arrancada con el perfil `h2` y el token de `ana`:

| Petición | Resultado |
|---|---|
| `GET /tasks/search?q=api` | `200`, ids `[9, 5]`: «Documentar la API con Swagger» y «Optimizar consultas de la API», en ese orden |
| `GET /tasks/search?q=API` | lo mismo: `[9, 5]` |
| `GET /tasks/search?q=zzz` | `200` con `[]` |
| `GET /tasks/search?q=%20%20` | `400` con `message` = `El parámetro 'q' es obligatorio.` |
| `GET /tasks/search` | `400` con el mismo mensaje |
| `GET /tasks/search?q=api` sin token | `401` |

## Restricciones para el agente

- No modifiques, borres ni desactives ningún test existente.
- No toques archivos fuera de `TaskService.java`, `TaskController.java` y las dos clases de test
  nuevas.
- Al terminar, `mvn -q test` tiene que pasar completo.

El pull request del proyecto final lleva además `semana3/`, `.github/skills/verificar-taskflow/casos-search.ps1`
y una línea nueva en `verificar.ps1`. Esos archivos los agregas tú en el proceso (PF-2 a PF-7 de la guía),
no el agente: no cuentan contra esta restricción.


[cost: 0% used · $0.30 left]
````

</details>


---

<sub>17s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\src\\main\\java\\com\\taskflow\\controller\\TaskController.java.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\main\java\com\taskflow\controller\TaskController.java`

<details>
<summary>150 lines</summary>

```
package com.taskflow.controller;

import com.taskflow.dto.TaskRequest;
import com.taskflow.dto.TaskResponse;
import com.taskflow.dto.TaskStatusUpdateRequest;
import com.taskflow.exception.ProjectNotFoundException;
import com.taskflow.exception.TaskNotFoundException;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.mapper.TaskMapper;
import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.service.ProjectService;
import com.taskflow.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * TaskController — la PUERTA HTTP de las tareas: CRUD completo, y la entidad Task NO sale por la
 * puerta: toda firma habla en DTOs (TaskRequest / TaskResponse).
 *
 * Contrato de responsabilidades: el controller traduce HTTP <-> dominio y delega. Además de
 * TaskService, inyecta ProjectService para el cableo Task↔Project (validar que el
 * proyecto exista al crear una tarea bajo su path).
 *
 * La checked TaskValidationException se declara con throws y SUBE al GlobalExceptionHandler (que la
 * mapea a 400). No se atrapa aquí porque tiene un handler global esperándola: una excepción se
 * maneja en la capa que PUEDE hacer algo con ella, y ésa es el advice.
 */
@RestController
@Tag(name = "Tasks", description = "CRUD de tareas: crear bajo un proyecto, leer, reemplazar, cambiar estado y borrar.")
public class TaskController {

    private final TaskService taskService;
    private final ProjectService projectService;

    public TaskController(TaskService taskService, ProjectService projectService) {
        this.taskService = taskService;
        this.projectService = projectService;
    }

    /** GET /tasks — todas o filtradas por ?status= / ?priority=. Devuelve TaskResponse. */
    @Operation(summary = "Lista tareas",
            description = "Todas las tareas, o filtradas por ?status= / ?priority=. Devuelve TaskResponse.")
    @GetMapping("/tasks")
    public List<TaskResponse> getTasks(
            @RequestParam(name = "status", required = false) TaskStatus status,
            @RequestParam(name = "priority", required = false) Priority priority) {
        List<Task> tareas;
        if (status != null) {
            tareas = taskService.porEstado(status);
        } else if (priority != null) {                 // mismo patrón que ?status=
            tareas = taskService.porPrioridad(priority);
        } else {
            tareas = taskService.listar();
        }
        return tareas.stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /tasks/search — busca por fragmento de título y devuelve los resultados ordenados. */
    @Operation(summary = "Busca tareas por título",
            description = "Busca en todos los proyectos por un fragmento del título, sin distinguir mayúsculas.")
    @GetMapping("/tasks/search")
    public List<TaskResponse> searchTasks(@RequestParam(name = "q", required = false) String q)
            throws TaskValidationException {
        return taskService.buscarPorTitulo(q).stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /tasks/overdue — tareas vencidas ordenadas por fecha de vencimiento ascendente. */
    @Operation(summary = "Lista tareas vencidas",
            description = "Devuelve las tareas vencidas en orden de fecha de vencimiento.")
    @GetMapping("/tasks/overdue")
    public List<TaskResponse> getOverdueTasks() {
        return taskService.vencidas().stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /tasks/unassigned — tareas sin responsable. */
    @Operation(summary = "Lista tareas sin responsable",
            description = "Devuelve las tareas sin responsable ordenadas por fecha de vencimiento.")
    @GetMapping("/tasks/unassigned")
    public List<TaskResponse> getUnassignedTasks() {
        return taskService.sinResponsable().stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /tasks/{id} — 200 con TaskResponse, o 404 uniforme (orElseThrow -> advice). */
    @Operation(summary = "Obtiene una tarea por id",
            description = "200 con el TaskResponse; 404 uniforme si el id no existe.")
    @GetMapping("/tasks/{id}")
    public TaskResponse getTaskPorId(@PathVariable("id") Long id) {
        Task task = taskService.buscarPorId(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        return TaskMapper.aResponse(task);
    }

    /**
     * POST /projects/{projectId}/tasks — crea una tarea bajo un proyecto. 201 + header Location
     * apuntando a donde el recurso SE LEE (/tasks/{id}), no a la URL de creación. @Valid dispara Bean
     * Validation (400 si falla). Cableo: si el proyecto no existe -> 404 (ProjectNotFoundException).
     */
    @Operation(summary = "Crea una tarea dentro de un proyecto",
            description = "El proyecto debe existir (404 si no). La tarea nace en estado TODO.")
    @PostMapping("/projects/{projectId}/tasks")
    public ResponseEntity<TaskResponse> createTask(@PathVariable("projectId") Long projectId,
                                                   @Valid @RequestBody TaskRequest request)
            throws TaskValidationException {
        projectService.buscarPorId(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
        Task creada = taskService.crear(request, projectId);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/tasks/{id}")
                .buildAndExpand(creada.getId())
                .toUri();
        return ResponseEntity.created(location).body(TaskMapper.aResponse(creada));
    }

    /** PUT /tasks/{id} — reemplazo COMPLETO. 200 con TaskResponse; 404 si no existe. */
    @Operation(summary = "Reemplaza una tarea por completo",
            description = "Semántica PUT: conserva id, status y projectId; el resto viene del cuerpo.")
    @PutMapping("/tasks/{id}")
    public TaskResponse updateTask(@PathVariable("id") Long id,
                                   @Valid @RequestBody TaskRequest request)
            throws TaskValidationException {
        Task actualizada = taskService.reemplazar(id, request);
        return TaskMapper.aResponse(actualizada);
    }

    /** DELETE /tasks/{id} — 204 No Content; 404 uniforme si no existe (advice). */
    @Operation(summary = "Borra una tarea",
            description = "204 No Content; 404 uniforme si la tarea no existe.")
    @DeleteMapping("/tasks/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable("id") Long id) {
        taskService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * PATCH /tasks/{id}/status — cambia SOLO el estado. 200 con TaskResponse; 404 si no existe; y
     * 422 si la regla de estado lo prohíbe (DONE sin assignee), vía TaskStateException.
     */
    @Operation(summary = "Cambia el estado de una tarea",
            description = "TODO/IN_PROGRESS/DONE. Pasar a DONE sin responsable responde 422.")
    @PatchMapping("/tasks/{id}/status")
    public TaskResponse patchStatus(@PathVariable("id") Long id,
                                    @Valid @RequestBody TaskStatusUpdateRequest request) {
        Task actualizada = taskService.cambiarStatus(id, request.status());
        return TaskMapper.aResponse(actualizada);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>17s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\src\\main\\java\\com\\taskflow\\service\\TaskService.java.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\main\java\com\taskflow\service\TaskService.java`

<details>
<summary>136 lines</summary>

```
package com.taskflow.service;

import com.taskflow.dto.TaskRequest;
import com.taskflow.exception.TaskNotFoundException;
import com.taskflow.exception.TaskStateException;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.mapper.TaskMapper;
import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.repository.TaskRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * TaskService — la capa de negocio de las tareas. Orquesta; las reglas viven en Task (título 3-120,
 * projectId obligatorio, dueDate no en el pasado al crear, no DONE sin assignee).
 *
 * Piezas clave:
 *   - crear(...) recibe el projectId del PATH (no un id fijo) y arma la entidad con el TaskMapper
 *     (que pasa por la factory Task.crear).
 *   - reemplazar (PUT), eliminar (DELETE) y cambiarStatus (PATCH); completar(...) DELEGA en
 *     cambiarStatus.
 *   - cambiarStatus TRADUCE la checked TaskValidationException que lanza setStatus a la unchecked
 *     TaskStateException -> el advice la mapea a 422. Sin tocar el dominio.
 *
 * La existencia del proyecto al crear (404) se valida en el controller (contra ProjectService): este
 * service no depende del repositorio de proyectos, y así el filtrado por proyecto vive solo en
 * ProjectService.tareasDe.
 */
@Service
public class TaskService {

    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    /**
     * Crea una tarea a partir del DTO de entrada y el projectId del PATH. El TaskMapper pasa por la
     * factory Task.crear (status=TODO, id=null, regla "dueDate no en el pasado"); el repositorio le
     * asigna el id en save. La checked sube al advice si el título o la fecha no cumplen (-> 400).
     */
    public Task crear(TaskRequest request, Long projectId) throws TaskValidationException {
        Task nueva = TaskMapper.aEntidadNueva(request, projectId);
        return repository.save(nueva);
    }

    /**
     * Reemplazo COMPLETO (PUT): busca la tarea (404 si no existe), y arma una tarea rehidratada con el
     * MISMO id, conservando status y projectId actuales; el resto viene del request. save hace upsert.
     */
    public Task reemplazar(Long id, TaskRequest request) throws TaskValidationException {
        Task actual = repository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        Task reemplazo = TaskMapper.aReemplazo(id, actual.getStatus(), actual.getProjectId(), request);
        return repository.save(reemplazo);
    }

    /**
     * Elimina una tarea (DELETE): existe -> borra (204 en el controller); no existe -> TaskNotFound
     * -> el advice responde 404. El findById previo hace explícito el "no existe" (vía Optional).
     */
    public void eliminar(Long id) {
        repository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        repository.deleteById(id);
    }

    /**
     * Cambia el estado (PATCH): busca la tarea (404 si no existe) y aplica setStatus, que puede lanzar
     * la CHECKED TaskValidationException por la regla "no DONE sin assignee". La CAPTURA y la TRADUCE
     * a la unchecked TaskStateException -> el advice la mapea a 422. El dominio (setStatus) no se toca.
     */
    public Task cambiarStatus(Long id, TaskStatus nuevoStatus) {
        Task task = repository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        try {
            task.setStatus(nuevoStatus);
        } catch (TaskValidationException e) {
            throw new TaskStateException(e.getMessage());
        }
        return repository.save(task);
    }

    /**
     * Completa una tarea (la pasa a DONE). DELEGA en cambiarStatus(id, DONE): un
     * solo camino para "cambiar de estado", que además hereda la traducción a 422.
     */
    public Task completar(Long id) {
        return cambiarStatus(id, TaskStatus.DONE);
    }

    /**
     * Lista todas las tareas ordenadas con la estrategia POR_URGENCIA (reuso LITERAL de la Strategy de
     * TaskOrders): vencidas primero, luego prioridad HIGH->LOW, luego fecha ascendente (nulls al final).
     */
    public List<Task> listar() {
        return repository.findAll().stream()
                .sorted(TaskOrders.POR_URGENCIA)
                .toList();
    }

    /** Busca por fragmento de título, sin distinguir mayúsculas y ordenada alfabéticamente. */
    public List<Task> buscarPorTitulo(String q) throws TaskValidationException {
        String consulta = q == null ? "" : q.strip();
        if (consulta.isEmpty()) {
            throw new TaskValidationException("El parámetro 'q' es obligatorio.");
        }
        return repository.findByTitleContainingIgnoreCase(consulta).stream()
                .sorted(TaskOrders.POR_TITULO)
                .toList();
    }

    /** Lista solo las tareas vencidas, ordenadas por fecha de vencimiento ascendente. */
    public List<Task> vencidas() {
        return repository.findAll().stream()
                .filter(Task::estaVencida)
                .sorted(TaskOrders.POR_FECHA)
                .toList();
    }

    /** Lista las tareas sin responsable, ordenadas por fecha de vencimiento ascendente. */
    public List<Task> sinResponsable() {
        return repository.findAll().stream()
                .filter(ReportService.SIN_ASIGNAR)
                .sorted(TaskOrders.POR_FECHA)
                .toList();
    }

    /** Filtra las tareas por estado (?status=). '==' entre enums es seguro. */
    public List<Task> porEstado(TaskStatus status) {
        return repository.findAll().stream()
                .filter(t -> t.getStatus() == status)
                .toList();
    }

    /** Busca una tarea por id: delega en el repositorio y deja subir el Optional TAL CUAL. */
    public Optional<Task> buscarPorId(Long id) {
        return repository.findById(id);
    }

    /** Filtro por prioridad (?priority=): MISMO patrón que porEstado. */
    public List<Task> porPrioridad(Priority priority) {
        return repository.findAll().stream()
                .filter(t -> t.getPriority() == priority)
                .toList();
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>17s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\src\\test\\java\\com\\taskflow\\slice\\BusquedaTareasControllerTest.java.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\test\java\com\taskflow\slice\BusquedaTareasControllerTest.java`

<details>
<summary>62 lines</summary>

```
package com.taskflow.slice;

import com.taskflow.controller.TaskController;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.security.JwtAuthenticationFilter;
import com.taskflow.service.ProjectService;
import com.taskflow.service.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Slice web de GET /tasks/search: contrato HTTP de la búsqueda. */
@WebMvcTest(TaskController.class)
@AutoConfigureMockMvc(addFilters = false)
class BusquedaTareasControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void buscarTareas_conCoincidencias_devuelve200ConIdsYTitulosEnOrden() throws Exception {
        when(taskService.buscarPorTitulo("api")).thenReturn(List.of(
                tarea(9L, "Documentar la API con Swagger"),
                tarea(5L, "Optimizar consultas de la API")));

        mockMvc.perform(get("/tasks/search").param("q", "api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(9))
                .andExpect(jsonPath("$[0].title").value("Documentar la API con Swagger"))
                .andExpect(jsonPath("$[1].id").value(5))
                .andExpect(jsonPath("$[1].title").value("Optimizar consultas de la API"));
    }

    @Test
    void buscarTareas_sinParametroQ_devuelve400ConMensajeUniforme() throws Exception {
        when(taskService.buscarPorTitulo(null))
                .thenThrow(new TaskValidationException("El parámetro 'q' es obligatorio."));

        mockMvc.perform(get("/tasks/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El parámetro 'q' es obligatorio."));
    }

    private Task tarea(Long id, String titulo) {
        try {
            return new Task(id, titulo, "desc", TaskStatus.TODO, Priority.MED, 1L, null, null);
        } catch (TaskValidationException e) {
            throw new IllegalStateException("dato de prueba inválido", e);
        }
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>17s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\src\\test\\java\\com\\taskflow\\unit\\BusquedaTareasServiceTest.java.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\test\java\com\taskflow\unit\BusquedaTareasServiceTest.java`

<details>
<summary>54 lines</summary>

```
package com.taskflow.unit;

import com.taskflow.exception.TaskValidationException;
import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.repository.TaskRepository;
import com.taskflow.service.TaskService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit de la búsqueda de tareas: repositorio mockeado y entidades reales. */
@ExtendWith(MockitoExtension.class)
class BusquedaTareasServiceTest {

    @Mock
    private TaskRepository repository;

    @InjectMocks
    private TaskService service;

    @Test
    void buscarPorTitulo_resultadosNoAlfabeticos_devuelveOrdenados() throws TaskValidationException {
        Task zulu = tarea(1L, "Zulu API guide");
        Task alpha = tarea(2L, "Alpha api guide");
        when(repository.findByTitleContainingIgnoreCase("api")).thenReturn(List.of(zulu, alpha));

        assertEquals(List.of(alpha, zulu), service.buscarPorTitulo("api"));
    }

    @Test
    void buscarPorTitulo_recortaConsulta_antesDeConsultarRepositorio() throws TaskValidationException {
        when(repository.findByTitleContainingIgnoreCase("api")).thenReturn(List.of());

        service.buscarPorTitulo("  api ");

        verify(repository).findByTitleContainingIgnoreCase("api");
    }

    @Test
    void buscarPorTitulo_consultaNula_lanzaValidacionYSinConsultarRepositorio() {
        assertThrows(TaskValidationException.class, () -> service.buscarPorTitulo(null));

        verify(repository, never()).findByTitleContainingIgnoreCase(anyString());
    }

    @Test
    void buscarPorTitulo_consultaVaciaTrasRecortar_lanzaValidacionYSinConsultarRepositorio() {
        assertThrows(TaskValidationException.class, () -> service.buscarPorTitulo("   "));

        verify(repository, never()).findByTitleContainingIgnoreCase(anyString());
    }

    private Task tarea(Long id, String titulo) throws TaskValidationException {
        return new Task(id, titulo, "desc", TaskStatus.TODO, Priority.MED, 1L, null, null);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>17s</sub>

### `rg`

**buscarPorTitulo|POR\_TITULO|@GetMapping\\("/tasks/\\{id\\}"\\)|findByTitleContainingIgnoreCase**

`"buscarPorTitulo|POR_TITULO|@GetMapping\("/tasks/\{id\}"\)|findByTitleContainingIgnoreCase" (src/main/java/com/taskflow)`

<details>
<summary>52 matches</summary>

```
[grep content: 16 matches across 5 file(s) under src/main/java/com/taskflow; delimited groups]

controller/TaskController.java (2 match(es)):
  79-     public List<TaskResponse> searchTasks(@RequestParam(name = "q", required = false) String q)
  80-             throws TaskValidationException {
  81:         return taskService.buscarPorTitulo(q).stream().map(TaskMapper::aResponse).toList();
  82-     }
  83- 
  101-     @Operation(summary = "Obtiene una tarea por id",
  102-             description = "200 con el TaskResponse; 404 uniforme si el id no existe.")
  103:     @GetMapping("/tasks/{id}")
  104-     public TaskResponse getTaskPorId(@PathVariable("id") Long id) {
  105-         Task task = taskService.buscarPorId(id)

repository/TaskRepository.java (5 match(es)):
  33- 
  34-     /** LIKE case-insensitive: título que CONTIENE el fragmento (la BD hace el filtrado). */
  35:     List<Task> findByTitleContainingIgnoreCase(String fragment);
  36- 
  37-     /** El complemento de findByStatus: todas MENOS las de ese estado (Not). Sirve a "pendientes". */

service/TaskService.java (3 match(es)):
  106- 
  107-     /** Busca por fragmento de título, sin distinguir mayúsculas y ordenada alfabéticamente. */
  108:     public List<Task> buscarPorTitulo(String q) throws TaskValidationException {
  109-         String consulta = q == null ? "" : q.strip();
  110-         if (consulta.isEmpty()) {
  111-             throw new TaskValidationException("El parámetro 'q' es obligatorio.");
  112-         }
  113:         return repository.findByTitleContainingIgnoreCase(consulta).stream()
  114:                 .sorted(TaskOrders.POR_TITULO)
  115-                 .toList();
  116-     }

service/TaskOrders.java (2 match(es)):
  31-                     Comparator.nullsLast(Comparator.naturalOrder()));
  32- 
  33:     /** POR_TITULO — orden alfabético por título, sin distinguir mayúsculas/minúsculas. */
  34:     public static final Comparator<Task> POR_TITULO =
  35-             Comparator.comparing(Task::getTitle, String.CASE_INSENSITIVE_ORDER);
  36- 

service/ReportService.java (4 match(es)):
  19-  * BD y dónde mandan los streams. Los métodos de consulta llevan un comentario que justifica la
  20-  * decisión. Tres categorías:
  21:  *   - DERIVED: el filtro/conteo lo hace la BD y viajan menos filas (buscarPorTitulo, porcentaje...).
  22-  *   - MIXTO: la BD filtra, el stream ordena porque el orden es regla de DOMINIO, no del dialecto.
  23-  *   - STREAMS: agrupaciones Map&lt;K, List&lt;Task&gt;&gt; que SQL GROUP BY no devuelve (da conteos);
  76-     /**
  77-      * Buscar por título: las tareas cuyo título CONTIENE q, sin distinguir mayúsculas.
  78:      * derived: el LIKE lo hace la BD (findByTitleContainingIgnoreCase); viajan menos filas que traer todo y filtrar en memoria.
  79-      */
  80:     public List<Task> buscarPorTitulo(String q) {
  81:         return repo.findByTitleContainingIgnoreCase(q);
  82-     }
  83- 

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>24s</sub>

### `rg`

**searchTasks|buscarPorTitulo|buscarTareas\_conCoincidencias|buscarTareas\_sinParametroQ|buscarPorTitulo\_resultadosNoAlfabeticos|buscarPorTitulo\_recortaConsulta|buscarPorTitulo\_consultaNula|buscarPorTitulo\_consultaVacia**

`"searchTasks|buscarPorTitulo|buscarTareas_conCoincidencias|buscarTareas_sinParametroQ|buscarPorTitulo_resultadosNoAlfabeticos|buscarPorTitulo_recortaConsulta|buscarPorTitulo_consultaNula|buscarPorTitulo_consultaVacia" (src/main/java/com/taskflow/controller/TaskController.java, src/main/java/com/taskflow/service/TaskService.java, src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java, src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java)`

<details>
<summary>16 matches</summary>

```
src/main/java/com/taskflow/controller/TaskController.java:79:    public List<TaskResponse> searchTasks(@RequestParam(name = "q", required = false) String q)
src/main/java/com/taskflow/controller/TaskController.java:81:        return taskService.buscarPorTitulo(q).stream().map(TaskMapper::aResponse).toList();
src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java:35:    void buscarPorTitulo_resultadosNoAlfabeticos_devuelveOrdenados() throws TaskValidationException {
src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java:40:        assertEquals(List.of(alpha, zulu), service.buscarPorTitulo("api"));
src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java:44:    void buscarPorTitulo_recortaConsulta_antesDeConsultarRepositorio() throws TaskValidationException {
src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java:47:        service.buscarPorTitulo("  api ");
src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java:53:    void buscarPorTitulo_consultaNula_lanzaValidacionYSinConsultarRepositorio() {
src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java:54:        assertThrows(TaskValidationException.class, () -> service.buscarPorTitulo(null));
src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java:60:    void buscarPorTitulo_consultaVaciaTrasRecortar_lanzaValidacionYSinConsultarRepositorio() {
src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java:61:        assertThrows(TaskValidationException.class, () -> service.buscarPorTitulo("   "));
src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java:43:    void buscarTareas_conCoincidencias_devuelve200ConIdsYTitulosEnOrden() throws Exception {
src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java:44:        when(taskService.buscarPorTitulo("api")).thenReturn(List.of(
src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java:58:    void buscarTareas_sinParametroQ_devuelve400ConMensajeUniforme() throws Exception {
src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java:59:        when(taskService.buscarPorTitulo(null))
src/main/java/com/taskflow/service/TaskService.java:108:    public List<Task> buscarPorTitulo(String q) throws TaskValidationException {

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>30s</sub>

### Copilot

| # | Gravedad | Archivo:línea | Punto de la checklist | Qué pasa | Qué harías |
|---|---|---|---|---|---|
| 1 | Sugerencia | `BusquedaTareasControllerTest.java:43` | Tests que prueban algo | Los tests nuevos cubren los casos exigidos en “Tests que deben existir”. No prueban directamente algunos resultados esperados: búsqueda con `API`, sin coincidencias (`[]`), `q` con espacios enviado por HTTP y petición sin token (`401`). | Añadir cobertura para esos casos si se quiere verificar también el comportamiento HTTP y la seguridad del endpoint. |

**Casos sin test:** `q=API`, `q=zzz`, `q=%20%20` por HTTP y búsqueda sin token. Los cuatro archivos del diff están dentro del alcance; no se modifican tests existentes. El servicio reutiliza el método del repositorio y `TaskOrders.POR_TITULO`, y el controlador usa `TaskMapper.aResponse`.

Veredicto: APROBADO

---

<sub>Generated by [GitHub Copilot CLI](https://github.com/features/copilot/cli)</sub>
