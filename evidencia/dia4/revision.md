# Copilot CLI Session

> [!NOTE]
> - **Session ID:** `ebc373c8-3f79-464d-b5b2-7194f6a79fb0`  
> - **Started:** 10/12/2026, 9:25:17 a.m.  
> - **Duration:** 35s  
> - **Exported:** 10/12/2026, 9:25:53 a.m.  

---

<sub>3s</sub>

### User

Revisa evidencia/dia4/summary.diff contra la especificación specs/summary.md.

---

<sub>4s</sub>

### `skill`

**verificar-taskflow**

<details>
<summary>Arguments</summary>

```json
{
  "skill": "verificar-taskflow"
}
```

</details>

```
Skill "verificar-taskflow" loaded successfully. Follow the instructions in the skill context.

[cost: 0% used · $0.30 left]
```


---

<sub>6s</sub>

### Copilot

Voy a contrastar el diff completo con la especificación y revisar el contexto actual de cada archivo modificado.

---

<sub>6s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\evidencia\\dia4\\summary.diff.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\evidencia\dia4\summary.diff`

<details>
<summary>261 lines</summary>

```diff
diff --git a/src/main/java/com/taskflow/controller/ProjectController.java b/src/main/java/com/taskflow/controller/ProjectController.java
index bef609e..e1faedb 100644
--- a/src/main/java/com/taskflow/controller/ProjectController.java
+++ b/src/main/java/com/taskflow/controller/ProjectController.java
@@ -2,6 +2,7 @@ package com.taskflow.controller;
 
 import com.taskflow.dto.ProjectRequest;
 import com.taskflow.dto.ProjectResponse;
+import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.dto.TaskResponse;
 import com.taskflow.exception.ProjectNotFoundException;
 import com.taskflow.mapper.ProjectMapper;
@@ -66,6 +67,16 @@ public class ProjectController {
         return ProjectMapper.aResponse(proyecto);
     }
 
+    /** GET /projects/{id}/summary — conteos por estado y tareas vencidas; 404 si no existe. */
+    @Operation(summary = "Resume las tareas de un proyecto",
+            description = "Devuelve el total, el conteo por cada estado y las tareas vencidas. 404 si el proyecto no existe.")
+    @GetMapping("/projects/{id}/summary")
+    public ProjectSummaryResponse getResumen(@PathVariable("id") Long id) {
+        Project proyecto = projectService.buscarPorId(id)
+                .orElseThrow(() -> new ProjectNotFoundException(id));
+        return projectService.resumen(proyecto);
+    }
+
     /**
      * GET /projects/{id}/tasks — las tareas de un proyecto como TaskResponse. Distinción clave:
      * proyecto inexistente -> 404 (orElseThrow); proyecto sin tareas -> 200 con []. El filtro
diff --git a/src/main/java/com/taskflow/dto/ProjectSummaryResponse.java b/src/main/java/com/taskflow/dto/ProjectSummaryResponse.java
new file mode 100644
index 0000000..38c95ac
--- /dev/null
+++ b/src/main/java/com/taskflow/dto/ProjectSummaryResponse.java
@@ -0,0 +1,14 @@
+package com.taskflow.dto;
+
+import com.taskflow.model.TaskStatus;
+
+import java.util.Map;
+
+public record ProjectSummaryResponse(
+        Long projectId,
+        String projectName,
+        long totalTasks,
+        Map<TaskStatus, Long> byStatus,
+        long overdue
+) {
+}
diff --git a/src/main/java/com/taskflow/mapper/ProjectMapper.java b/src/main/java/com/taskflow/mapper/ProjectMapper.java
index 38f44a0..ba1e301 100644
--- a/src/main/java/com/taskflow/mapper/ProjectMapper.java
+++ b/src/main/java/com/taskflow/mapper/ProjectMapper.java
@@ -1,7 +1,11 @@
 package com.taskflow.mapper;
 
 import com.taskflow.dto.ProjectResponse;
+import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.model.Project;
+import com.taskflow.model.TaskStatus;
+
+import java.util.Map;
 
 /**
  * ProjectMapper — puente DTO &lt;-&gt; dominio del lado Project. Estático, a mano, sin MapStruct.
@@ -21,4 +25,10 @@ public final class ProjectMapper {
         return new ProjectResponse(p.getId(), p.getName(), p.getDescription(),
                 p.getOwnerId(), p.getCreatedAt());
     }
+
+    /** Conteos calculados por el service -> DTO de salida del resumen del proyecto. */
+    public static ProjectSummaryResponse aResumen(Long projectId, String projectName, long totalTasks,
+                                                   Map<TaskStatus, Long> byStatus, long overdue) {
+        return new ProjectSummaryResponse(projectId, projectName, totalTasks, byStatus, overdue);
+    }
 }
diff --git a/src/main/java/com/taskflow/service/ProjectService.java b/src/main/java/com/taskflow/service/ProjectService.java
index b3e9d0f..ef46dce 100644
--- a/src/main/java/com/taskflow/service/ProjectService.java
+++ b/src/main/java/com/taskflow/service/ProjectService.java
@@ -1,9 +1,12 @@
 package com.taskflow.service;
 
 import com.taskflow.dto.ProjectRequest;
+import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.exception.ProjectNotFoundException;
+import com.taskflow.mapper.ProjectMapper;
 import com.taskflow.model.Project;
 import com.taskflow.model.Task;
+import com.taskflow.model.TaskStatus;
 import com.taskflow.model.User;
 import com.taskflow.repository.ProjectRepository;
 import com.taskflow.repository.TaskRepository;
@@ -12,7 +15,9 @@ import org.springframework.security.core.userdetails.UsernameNotFoundException;
 import org.springframework.stereotype.Service;
 
 import java.time.LocalDate;
+import java.util.EnumMap;
 import java.util.List;
+import java.util.Map;
 import java.util.Optional;
 
 /**
@@ -60,6 +65,19 @@ public class ProjectService {
         return taskRepository.findByProjectId(projectId);
     }
 
+    /** Resumen de tareas de un proyecto, incluyendo todos los estados posibles y sus vencidas. */
+    public ProjectSummaryResponse resumen(Project proyecto) {
+        List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
+        Map<TaskStatus, Long> porEstado = new EnumMap<>(TaskStatus.class);
+        for (TaskStatus estado : TaskStatus.values()) {
+            porEstado.put(estado, 0L);
+        }
+        tareas.forEach(tarea -> porEstado.merge(tarea.getStatus(), 1L, Long::sum));
+        long vencidas = tareas.stream().filter(Task::estaVencida).count();
+
+        return ProjectMapper.aResumen(proyecto.getId(), proyecto.getName(), tareas.size(), porEstado, vencidas);
+    }
+
     /**
      * Crea un proyecto (POST): el request trae name y description; el ownerId NO es una constante
      * — se resuelve del USERNAME AUTENTICADO (el que puso el JWT en el
diff --git a/src/test/java/com/taskflow/slice/ProjectSummaryControllerTest.java b/src/test/java/com/taskflow/slice/ProjectSummaryControllerTest.java
new file mode 100644
index 0000000..cc0a752
--- /dev/null
+++ b/src/test/java/com/taskflow/slice/ProjectSummaryControllerTest.java
@@ -0,0 +1,65 @@
+package com.taskflow.slice;
+
+import com.taskflow.controller.ProjectController;
+import com.taskflow.dto.ProjectSummaryResponse;
+import com.taskflow.model.Project;
+import com.taskflow.model.TaskStatus;
+import com.taskflow.security.JwtAuthenticationFilter;
+import com.taskflow.service.ProjectService;
+import org.junit.jupiter.api.Test;
+import org.springframework.beans.factory.annotation.Autowired;
+import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
+import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
+import org.springframework.test.context.bean.override.mockito.MockitoBean;
+import org.springframework.test.web.servlet.MockMvc;
+
+import java.util.Map;
+import java.util.Optional;
+
+import static org.mockito.ArgumentMatchers.any;
+import static org.mockito.Mockito.when;
+import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
+
+@WebMvcTest(ProjectController.class)
+@AutoConfigureMockMvc(addFilters = false)
+class ProjectSummaryControllerTest {
+
+    @Autowired
+    private MockMvc mockMvc;
+
+    @MockitoBean
+    private ProjectService projectService;
+
+    @MockitoBean
+    private JwtAuthenticationFilter jwtAuthenticationFilter;
+
+    @Test
+    void getResumen_proyectoExistente_devuelve200ConCadaCampo() throws Exception {
+        when(projectService.buscarPorId(2L))
+                .thenReturn(Optional.of(new Project(2L, "App Móvil", "d", 1L, null)));
+        when(projectService.resumen(any(Project.class))).thenReturn(new ProjectSummaryResponse(
+                2L, "App Móvil", 4,
+                Map.of(TaskStatus.TODO, 1L, TaskStatus.IN_PROGRESS, 2L, TaskStatus.DONE, 1L), 1));
+
+        mockMvc.perform(get("/projects/2/summary"))
+                .andExpect(status().isOk())
+                .andExpect(jsonPath("$.projectId").value(2))
+                .andExpect(jsonPath("$.projectName").value("App Móvil"))
+                .andExpect(jsonPath("$.totalTasks").value(4))
+                .andExpect(jsonPath("$.byStatus.TODO").value(1))
+                .andExpect(jsonPath("$.byStatus.IN_PROGRESS").value(2))
+                .andExpect(jsonPath("$.byStatus.DONE").value(1))
+                .andExpect(jsonPath("$.overdue").value(1));
+    }
+
+    @Test
+    void getResumen_proyectoInexistente_devuelve404() throws Exception {
+        when(projectService.buscarPorId(99L)).thenReturn(Optional.empty());
+
+        mockMvc.perform(get("/projects/99/summary"))
+                .andExpect(status().isNotFound())
+                .andExpect(jsonPath("$.status").value(404));
+    }
+}
diff --git a/src/test/java/com/taskflow/unit/ProjectSummaryServiceTest.java b/src/test/java/com/taskflow/unit/ProjectSummaryServiceTest.java
new file mode 100644
index 0000000..ade6b0a
--- /dev/null
+++ b/src/test/java/com/taskflow/unit/ProjectSummaryServiceTest.java
@@ -0,0 +1,68 @@
+package com.taskflow.unit;
+
+import com.taskflow.dto.ProjectSummaryResponse;
+import com.taskflow.exception.TaskValidationException;
+import com.taskflow.model.Priority;
+import com.taskflow.model.Project;
+import com.taskflow.model.Task;
+import com.taskflow.model.TaskStatus;
+import com.taskflow.repository.ProjectRepository;
+import com.taskflow.repository.TaskRepository;
+import com.taskflow.repository.UserRepository;
+import com.taskflow.service.ProjectService;
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.extension.ExtendWith;
+import org.mockito.InjectMocks;
+import org.mockito.Mock;
+import org.mockito.junit.jupiter.MockitoExtension;
+
+import java.time.LocalDate;
+import java.util.List;
+import java.util.Map;
+
+import static org.junit.jupiter.api.Assertions.assertEquals;
+import static org.mockito.Mockito.when;
+
+@ExtendWith(MockitoExtension.class)
+class ProjectSummaryServiceTest {
+
+    @Mock
+    private ProjectRepository projectRepository;
+
+    @Mock
+    private TaskRepository taskRepository;
+
+    @Mock
+    private UserRepository userRepository;
+
+    @InjectMocks
+    private ProjectService service;
+
+    private final Project proyecto = new Project(2L, "App Móvil", "d", 1L, null);
+
+    @Test
+    void resumen_cuentaTareasPorEstadoYVencidas() throws TaskValidationException {
+        when(taskRepository.findByProjectId(2L)).thenReturn(List.of(
+                tarea(1L, TaskStatus.TODO, LocalDate.now().minusDays(1)),
+                tarea(2L, TaskStatus.TODO, null),
+                tarea(3L, TaskStatus.IN_PROGRESS, null),
+                tarea(4L, TaskStatus.DONE, LocalDate.now().minusDays(1))));
+
+        ProjectSummaryResponse esperado = new ProjectSummaryResponse(2L, "App Móvil", 4,
+                Map.of(TaskStatus.TODO, 2L, TaskStatus.IN_PROGRESS, 1L, TaskStatus.DONE, 1L), 1);
+        assertEquals(esperado, service.resumen(proyecto));
+    }
+
+    @Test
+    void resumen_proyectoSinTareas_devuelveContadoresEnCero() {
+        when(taskRepository.findByProjectId(2L)).thenReturn(List.of());
+
+        ProjectSummaryResponse esperado = new ProjectSummaryResponse(2L, "App Móvil", 0,
+                Map.of(TaskStatus.TODO, 0L, TaskStatus.IN_PROGRESS, 0L, TaskStatus.DONE, 0L), 0);
+        assertEquals(esperado, service.resumen(proyecto));
+    }
+
+    private Task tarea(Long id, TaskStatus estado, LocalDate dueDate) throws TaskValidationException {
+        return new Task(id, "Tarea " + id, "d", estado, Priority.MED, 2L, 1L, dueDate);
+    }
+}


[cost: 0% used · $0.30 left]
```

</details>


---

<sub>7s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\specs\\summary.md.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\specs\summary.md`

<details>
<summary>53 lines</summary>

````
## Qué se pide

Un endpoint nuevo, `GET /projects/{id}/summary`, que resume un proyecto: **cuántas tareas tiene en
cada estado y cuántas están vencidas**. Sirve para pintar un tablero sin descargar todas las tareas del
proyecto. Pide el token de `POST /auth/login`, como todo lo que no es público.

## Respuesta 200

```json
{
  "projectId": 2,
  "projectName": "App Móvil",
  "totalTasks": 4,
  "byStatus": { "TODO": 1, "IN_PROGRESS": 2, "DONE": 1 },
  "overdue": 1
}
```

| Campo | Tipo | Qué es |
|---|---|---|
| `projectId` | número | el `id` del proyecto pedido |
| `projectName` | texto | el `name` del proyecto |
| `totalTasks` | número | cuántas tareas tiene el proyecto |
| `byStatus` | objeto | una clave por cada valor de `TaskStatus` (`TODO`, `IN_PROGRESS`, `DONE`), **siempre las tres**, aunque valgan 0 |
| `overdue` | número | cuántas tareas del proyecto cumplen `Task.estaVencida()` |

## Reglas

1. **Vencida** es exactamente lo que ya dice `Task.estaVencida()`: tiene fecha límite, la fecha ya pasó y
   el estado no es `DONE`. Se reutiliza ese método; no se reescribe la regla en el servicio.
2. Un proyecto **sin tareas** responde 200 con `totalTasks` 0, las tres claves de `byStatus` en 0 y `overdue` 0.
3. Un proyecto **que no existe** responde **404** con el `ErrorResponse` uniforme de siempre
   (`ProjectNotFoundException`, igual que `GET /projects/{id}`).
4. **Sin token** responde **401**, como todo lo que no es público.
5. Cualquier usuario autenticado puede pedir el resumen de cualquier proyecto (igual que `GET /projects/{id}/tasks`).

## Resultado esperado con la semilla del perfil `h2`

| Petición | `totalTasks` | `byStatus` | `overdue` |
|---|---|---|---|
| `GET /projects/1/summary` | 5 | `TODO` 3 · `IN_PROGRESS` 1 · `DONE` 1 | 0 (la tarea 2 tiene fecha pasada, pero está `DONE`) |
| `GET /projects/2/summary` | 4 | `TODO` 1 · `IN_PROGRESS` 2 · `DONE` 1 | 1 (la tarea 7) |
| `GET /projects/3/summary` | 0 | `TODO` 0 · `IN_PROGRESS` 0 · `DONE` 0 | 0 |
| `GET /projects/99/summary` | — | — | 404 |

Si antes de probar creaste tareas en un proyecto (por la UI o con el servidor MCP), `totalTasks` y
`TODO` de ese proyecto suben en la misma cantidad. Al reiniciar la app con el perfil `h2` vuelven a
ser los de la tabla.

## Cómo se construye (convenciones de TaskFlow)

- DTO de salida: un `record` en `com.taskflow.dto`, `ProjectSummaryResponse`.
- La lógica de conteo va en el servicio (`ProjectService`), no en el controller.
- El controller solo traduce HTTP: busca el proyecto (404 si no existe) y delega.
- Tests:
  - **unit** del servicio con Mockito: un proyecto con tareas en los tres estados y una vencida; un proyecto sin tareas.
  - **slice** `@WebMvcTest` del controller: 200 con el JSON de arriba y 404 con un proyecto inexistente.
- `mvn -q test` en verde al terminar, sin modificar tests existentes.

## Criterios de aceptación

- [ ] `GET /projects/2/summary` con el token de `ana` devuelve el JSON del ejemplo.
- [ ] `GET /projects/3/summary` devuelve ceros en los cinco números.
- [ ] `GET /projects/99/summary` devuelve 404.
- [ ] `mvn -q test` en verde: los tests de antes más los nuevos.


[cost: 0% used · $0.30 left]
````

</details>


---

<sub>7s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc`

<details>
<summary>22 lines</summary>

```
.classpath
.dockerignore
.env.example
.git
.gitattributes
.github
.gitignore
.project
.settings
Dockerfile
README.md
docker-compose.yml
docs
evidencia
issues
pom.xml
postman
specs
src
target
taskflow-mcp

[cost: 0% used · $0.30 left]
```

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\src\\main\\java\\com\\taskflow\\controller\\ProjectController.java.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\main\java\com\taskflow\controller\ProjectController.java`

<details>
<summary>134 lines</summary>

```
package com.taskflow.controller;

import com.taskflow.dto.ProjectRequest;
import com.taskflow.dto.ProjectResponse;
import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.dto.TaskResponse;
import com.taskflow.exception.ProjectNotFoundException;
import com.taskflow.mapper.ProjectMapper;
import com.taskflow.mapper.TaskMapper;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
 * ProjectController — la puerta HTTP de los proyectos: CRUD completo, en DTOs
 * (ProjectRequest / ProjectResponse); las tareas de un proyecto salen como TaskResponse.
 *
 * Repetición deliberada del patrón de TaskController: mismos gestos (201 + Location, @Valid, 404 vía
 * orElseThrow -> advice). Con el lado Project queda completa la tabla de endpoints de la API (menos /auth/*).
 */
@RestController
@Tag(name = "Projects", description = "CRUD de proyectos y sus tareas. Borrar un proyecto arrastra sus tareas (cascada).")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    /** GET /projects — todos los proyectos como ProjectResponse. */
    @Operation(summary = "Lista todos los proyectos",
            description = "Devuelve todos los proyectos como ProjectResponse (lista vacía si no hay ninguno).")
    @GetMapping("/projects")
    public List<ProjectResponse> getProjects() {
        return projectService.listar().stream()
                .map(ProjectMapper::aResponse)
                .toList();
    }

    /** GET /projects/{id} — 200 con ProjectResponse; 404 uniforme si no existe. */
    @Operation(summary = "Obtiene un proyecto por id",
            description = "200 con el ProjectResponse; 404 uniforme si el id no existe.")
    @GetMapping("/projects/{id}")
    public ProjectResponse getProject(@PathVariable("id") Long id) {
        Project proyecto = projectService.buscarPorId(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        return ProjectMapper.aResponse(proyecto);
    }

    /** GET /projects/{id}/summary — conteos por estado y tareas vencidas; 404 si no existe. */
    @Operation(summary = "Resume las tareas de un proyecto",
            description = "Devuelve el total, el conteo por cada estado y las tareas vencidas. 404 si el proyecto no existe.")
    @GetMapping("/projects/{id}/summary")
    public ProjectSummaryResponse getResumen(@PathVariable("id") Long id) {
        Project proyecto = projectService.buscarPorId(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        return projectService.resumen(proyecto);
    }

    /**
     * GET /projects/{id}/tasks — las tareas de un proyecto como TaskResponse. Distinción clave:
     * proyecto inexistente -> 404 (orElseThrow); proyecto sin tareas -> 200 con []. El filtro
     * ?status= es opcional (mismo enum que /tasks). Delega en ProjectService.tareasDe.
     */
    @Operation(summary = "Lista las tareas de un proyecto",
            description = "Tareas del proyecto como TaskResponse; 404 si el proyecto no existe, 200 con [] si no tiene tareas. Filtro opcional ?status=.")
    @GetMapping("/projects/{id}/tasks")
    public List<TaskResponse> getTareasDeProyecto(
            @PathVariable("id") Long id,
            @RequestParam(name = "status", required = false) TaskStatus status) {   // status: opcional
        projectService.buscarPorId(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        List<Task> tareas = projectService.tareasDe(id);
        if (status != null) {                          // filtro opcional por estado
            tareas = tareas.stream().filter(t -> t.getStatus() == status).toList();
        }
        return tareas.stream().map(TaskMapper::aResponse).toList();
    }

    /**
     * POST /projects — 201 + Location a /projects/{id}. @Valid dispara Bean Validation (400 si falla).
     * El owner sale del JWT — el Authentication (inyectado por Spring Security) trae el username
     * del token; el service lo resuelve a ownerId. El dueño es QUIEN crea, no una constante.
     */
    @Operation(summary = "Crea un proyecto",
            description = "El owner se toma del usuario autenticado (el username del JWT).")
    @PostMapping("/projects")
    public ResponseEntity<ProjectResponse> createProject(@Valid @RequestBody ProjectRequest request,
                                                         Authentication authentication) {
        Project creado = projectService.crear(request, authentication.getName());
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/projects/{id}")
                .buildAndExpand(creado.getId())
                .toUri();
        return ResponseEntity.created(location).body(ProjectMapper.aResponse(creado));
    }

    /** PUT /projects/{id} — reemplazo COMPLETO. 200 con ProjectResponse; 404 si no existe. */
    @Operation(summary = "Reemplaza un proyecto",
            description = "Conserva id, owner y createdAt; name y description vienen del cuerpo.")
    @PutMapping("/projects/{id}")
    public ProjectResponse updateProject(@PathVariable("id") Long id,
                                         @Valid @RequestBody ProjectRequest request) {
        Project actualizado = projectService.reemplazar(id, request);
        return ProjectMapper.aResponse(actualizado);
    }

    /**
     * DELETE /projects/{id} — 204 No Content; 404 si no existe. Borra en cascada las tareas del
     * proyecto (regla "no Task sin Project").
     *
     * La regla de negocio, aplicada: @PreAuthorize se evalúa ANTES del método: pasa si el
     * usuario es ADMIN o es el owner del proyecto (bean @projectSecurity, data-driven). Un USER que no
     * es owner -> 403 (la API SÍ sabe quién es, por eso 403 y no 401). Proyecto inexistente ->
     * esOwner devuelve true a propósito para que hable el 404 del servicio.
     */
    @Operation(summary = "Borra un proyecto y sus tareas",
            description = "Solo ADMIN o el owner. Un USER no-owner recibe 403.")
    @PreAuthorize("hasRole('ADMIN') or @projectSecurity.esOwner(#id, authentication.name)")
    @DeleteMapping("/projects/{id}")
    public ResponseEntity<Void> deleteProject(@PathVariable("id") Long id) {
        projectService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\src\\main\\java\\com\\taskflow\\dto\\ProjectSummaryResponse.java.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\main\java\com\taskflow\dto\ProjectSummaryResponse.java`

<details>
<summary>12 lines</summary>

```
package com.taskflow.dto;

import com.taskflow.model.TaskStatus;

import java.util.Map;

public record ProjectSummaryResponse(
        Long projectId,
        String projectName,
        long totalTasks,
        Map<TaskStatus, Long> byStatus,
        long overdue
) {
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\src\\main\\java\\com\\taskflow\\mapper\\ProjectMapper.java.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\main\java\com\taskflow\mapper\ProjectMapper.java`

<details>
<summary>29 lines</summary>

```
package com.taskflow.mapper;

import com.taskflow.dto.ProjectResponse;
import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.model.Project;
import com.taskflow.model.TaskStatus;

import java.util.Map;

/**
 * ProjectMapper — puente DTO &lt;-&gt; dominio del lado Project. Estático, a mano, sin MapStruct.
 *
 * Mapeo trivial: la entidad guarda 'ownerId' directo (no un objeto User), así que aResponse no
 * deriva el id desde un objeto — lee p.getOwnerId() tal cual. Cuando el
 * dominio coincide con el contrato de salida (ProjectResponse con ownerId Long), el mapeo es una línea.
 */
public final class ProjectMapper {

    private ProjectMapper() {
        // no instanciable
    }

    /** Entidad -> DTO de salida. ownerId sale directo del campo (sin puente por objeto). */
    public static ProjectResponse aResponse(Project p) {
        return new ProjectResponse(p.getId(), p.getName(), p.getDescription(),
                p.getOwnerId(), p.getCreatedAt());
    }

    /** Conteos calculados por el service -> DTO de salida del resumen del proyecto. */
    public static ProjectSummaryResponse aResumen(Long projectId, String projectName, long totalTasks,
                                                   Map<TaskStatus, Long> byStatus, long overdue) {
        return new ProjectSummaryResponse(projectId, projectName, totalTasks, byStatus, overdue);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\src\\main\\java\\com\\taskflow\\service\\ProjectService.java.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\main\java\com\taskflow\service\ProjectService.java`

<details>
<summary>108 lines</summary>

```
package com.taskflow.service;

import com.taskflow.dto.ProjectRequest;
import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.exception.ProjectNotFoundException;
import com.taskflow.mapper.ProjectMapper;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.model.User;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.UserRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * ProjectService — la capa de negocio del lado Project. Cero HTTP aquí (el "no existe" se traduce con
 * orElseThrow -> ProjectNotFoundException; el advice le pone el 404).
 *
 * Dos decisiones que se ven aquí:
 *   - Project guarda un ownerId (Long), no un objeto User, así que 'crear' y 'reemplazar' manejan
 *     ese Long. 'crear' construye con id null y la BD asigna el id (IDENTITY).
 *   - 'tareasDe' usa la derived query taskRepository.findByProjectId(id) en vez de filtrar findAll()
 *     con un stream: el filtro lo hace la BD.
 */
@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;   // para resolver el owner desde el username del JWT

    public ProjectService(ProjectRepository projectRepository, TaskRepository taskRepository,
                          UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    /** Todos los proyectos. */
    public List<Project> listar() {
        return projectRepository.findAll();
    }

    /** Un proyecto por id (el Optional sube tal cual: el controller decide 404 vs 200). */
    public Optional<Project> buscarPorId(Long id) {
        return projectRepository.findById(id);
    }

    /**
     * Las tareas de un proyecto, con la derived query taskRepository.findByProjectId(projectId):
     * el WHERE project_id = ? lo hace
     * la BD (viajan solo las filas del proyecto). "no existe el proyecto" (404) lo decide el
     * controller con buscarPorId; ESTE método, si el proyecto existe pero no tiene tareas, devuelve
     * [] (-> 200 con []). No son lo mismo.
     */
    public List<Task> tareasDe(Long projectId) {
        return taskRepository.findByProjectId(projectId);
    }

    /** Resumen de tareas de un proyecto, incluyendo todos los estados posibles y sus vencidas. */
    public ProjectSummaryResponse resumen(Project proyecto) {
        List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
        Map<TaskStatus, Long> porEstado = new EnumMap<>(TaskStatus.class);
        for (TaskStatus estado : TaskStatus.values()) {
            porEstado.put(estado, 0L);
        }
        tareas.forEach(tarea -> porEstado.merge(tarea.getStatus(), 1L, Long::sum));
        long vencidas = tareas.stream().filter(Task::estaVencida).count();

        return ProjectMapper.aResumen(proyecto.getId(), proyecto.getName(), tareas.size(), porEstado, vencidas);
    }

    /**
     * Crea un proyecto (POST): el request trae name y description; el ownerId NO es una constante
     * — se resuelve del USERNAME AUTENTICADO (el que puso el JWT en el
     * Authentication). El dueño no lo decide el cliente ni una semilla: es QUIEN llama. createdAt = hoy;
     * id == null -> la BD lo asigna (IDENTITY).
     */
    public Project crear(ProjectRequest request, String ownerUsername) {
        User owner = userRepository.findByUsername(ownerUsername)
                .orElseThrow(() -> new UsernameNotFoundException(ownerUsername));
        Project nuevo = new Project(null, request.name(), request.description(),
                owner.getId(), LocalDate.now());
        return projectRepository.save(nuevo);
    }

    /**
     * Reemplazo COMPLETO (PUT): existe -> reconstruye con el MISMO id, conservando ownerId y createdAt
     * (el cliente no los toca); name y description vienen del request. save con id presente = update.
     * No existe -> 404.
     */
    public Project reemplazar(Long id, ProjectRequest request) {
        Project actual = projectRepository.findById(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        Project reemplazo = new Project(actual.getId(), request.name(), request.description(),
                actual.getOwnerId(), actual.getCreatedAt());
        return projectRepository.save(reemplazo);
    }

    /**
     * Elimina un proyecto (DELETE) con CASCADA MANUAL: borra primero sus tareas (regla "no Task sin
     * Project" — y además la FK task.project_id lo EXIGE: borrar el proyecto con tareas colgando daría
     * una violación de integridad) y luego el proyecto. No existe -> 404. La regla owner/ADMIN no
     * vive aquí: la aplica el @PreAuthorize del controller antes de llegar a este método.
     */
    public void eliminar(Long id) {
        projectRepository.findById(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        tareasDe(id).forEach(t -> taskRepository.deleteById(t.getId()));   // cascada manual (la FK obliga el orden)
        projectRepository.deleteById(id);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\src\\test\\java\\com\\taskflow\\slice\\ProjectSummaryControllerTest.java.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\test\java\com\taskflow\slice\ProjectSummaryControllerTest.java`

<details>
<summary>55 lines</summary>

```
package com.taskflow.slice;

import com.taskflow.controller.ProjectController;
import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.model.Project;
import com.taskflow.model.TaskStatus;
import com.taskflow.security.JwtAuthenticationFilter;
import com.taskflow.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProjectController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProjectSummaryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void getResumen_proyectoExistente_devuelve200ConCadaCampo() throws Exception {
        when(projectService.buscarPorId(2L))
                .thenReturn(Optional.of(new Project(2L, "App Móvil", "d", 1L, null)));
        when(projectService.resumen(any(Project.class))).thenReturn(new ProjectSummaryResponse(
                2L, "App Móvil", 4,
                Map.of(TaskStatus.TODO, 1L, TaskStatus.IN_PROGRESS, 2L, TaskStatus.DONE, 1L), 1));

        mockMvc.perform(get("/projects/2/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(2))
                .andExpect(jsonPath("$.projectName").value("App Móvil"))
                .andExpect(jsonPath("$.totalTasks").value(4))
                .andExpect(jsonPath("$.byStatus.TODO").value(1))
                .andExpect(jsonPath("$.byStatus.IN_PROGRESS").value(2))
                .andExpect(jsonPath("$.byStatus.DONE").value(1))
                .andExpect(jsonPath("$.overdue").value(1));
    }

    @Test
    void getResumen_proyectoInexistente_devuelve404() throws Exception {
        when(projectService.buscarPorId(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/projects/99/summary"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\src\\test\\java\\com\\taskflow\\unit\\ProjectSummaryServiceTest.java.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\test\java\com\taskflow\unit\ProjectSummaryServiceTest.java`

<details>
<summary>55 lines</summary>

```
package com.taskflow.unit;

import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.model.Priority;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.UserRepository;
import com.taskflow.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectSummaryServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProjectService service;

    private final Project proyecto = new Project(2L, "App Móvil", "d", 1L, null);

    @Test
    void resumen_cuentaTareasPorEstadoYVencidas() throws TaskValidationException {
        when(taskRepository.findByProjectId(2L)).thenReturn(List.of(
                tarea(1L, TaskStatus.TODO, LocalDate.now().minusDays(1)),
                tarea(2L, TaskStatus.TODO, null),
                tarea(3L, TaskStatus.IN_PROGRESS, null),
                tarea(4L, TaskStatus.DONE, LocalDate.now().minusDays(1))));

        ProjectSummaryResponse esperado = new ProjectSummaryResponse(2L, "App Móvil", 4,
                Map.of(TaskStatus.TODO, 2L, TaskStatus.IN_PROGRESS, 1L, TaskStatus.DONE, 1L), 1);
        assertEquals(esperado, service.resumen(proyecto));
    }

    @Test
    void resumen_proyectoSinTareas_devuelveContadoresEnCero() {
        when(taskRepository.findByProjectId(2L)).thenReturn(List.of());

        ProjectSummaryResponse esperado = new ProjectSummaryResponse(2L, "App Móvil", 0,
                Map.of(TaskStatus.TODO, 0L, TaskStatus.IN_PROGRESS, 0L, TaskStatus.DONE, 0L), 0);
        assertEquals(esperado, service.resumen(proyecto));
    }

    private Task tarea(Long id, TaskStatus estado, LocalDate dueDate) throws TaskValidationException {
        return new Task(id, "Tarea " + id, "d", estado, Priority.MED, 2L, 1L, dueDate);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\src\\main\\java\\com\\taskflow\\model\\Task.java.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\main\java\com\taskflow\model\Task.java`

<details>
<summary>226 lines</summary>

```
package com.taskflow.model;

import com.taskflow.exception.TaskValidationException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Task — entidad central del dominio TaskFlow (persistida con JPA).
 *
 * Es una clase de dominio normal (8 campos, validaciones, comportamiento): NO hay un "modelo de
 * BD" aparte. Lo que la hace entidad, todo por anotación:
 *   - @Entity + @Table(name = "tasks"): esta clase mapea a la tabla TASKS.
 *   - @Id + @GeneratedValue(IDENTITY): el id lo asigna la BD (columna autoincremental). Nada de
 *     secuencia manual en Java: el id lo pone la BD y nadie más.
 *   - @Enumerated(STRING) en status y priority: se guardan como TEXTO ('TODO'), NUNCA como ORDINAL
 *     (0,1,2): reordenar o insertar un enum corrompería datos históricos. El orden LOW,MED,HIGH
 *     es contrato del SORT (compareTo), no del almacenamiento.
 *   - relación @ManyToOne Task->Project (patrón "asociación de solo lectura"): la COLUMNA la
 *     manda el escalar 'projectId' (por eso Task.crear, TaskService, mappers y DTOs hablan de projectId);
 *     el objeto 'project' solo NAVEGA. Frase ancla: "la columna manda; el objeto navega".
 *
 * Tensión JPA vs validaciones: JPA rehidrata
 * por reflexión con un constructor sin args protegido, SIN pasar por las validaciones. Está bien:
 * Task.crear(...) sigue siendo el ÚNICO camino de CREACIÓN de negocio; JPA solo REHIDRATA datos que
 * ya existían (la distinción crear/rehidratar).
 *
 * OJO: las columnas persistentes NO pueden ser 'final' (JPA las escribe por reflexión tras el no-arg);
 * por eso title/description/projectId/dueDate no son 'final'. La inmutabilidad
 * de negocio la sigue garantizando la ausencia de setters públicos para esos campos.
 */
@Entity
@Table(name = "tasks")
public class Task implements Comparable<Task> {

    // Reglas de longitud del título (regla de negocio).
    private static final int TITULO_MIN = 3;
    private static final int TITULO_MAX = 120;

    // id nace null; lo asigna la BD (IDENTITY). Ver setId (uso interno de JPA/repo).
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    private String description;                 // por convención -> columna DESCRIPTION

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status;                  // texto 'TODO'/'IN_PROGRESS'/'DONE' (nunca 0/1/2)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;                  // texto 'LOW'/'MED'/'HIGH'

    // La COLUMNA project_id la posee este escalar (insertable/updatable por default). Sigue siendo
    // el dueño: Task.crear, el mapper y el servicio hablan con projectId, no con el objeto.
    @Column(name = "project_id", nullable = false)
    private Long projectId;

    // assigneeId se queda Long a secas (juicio explícito): es nullable, NUNCA navegamos al User
    // completo al leer tareas, y las derived queries operan igual. No toda FK necesita ser objeto:
    // mapea objeto cuando NAVEGAS, deja el id cuando solo REFERENCIAS.
    @Column(name = "assignee_id")
    private Long assigneeId;

    private LocalDate dueDate;                  // por convención -> columna DUE_DATE (camelCase->snake_case)

    /**
     * Asociación de SOLO LECTURA hacia el proyecto. Comparte la MISMA columna project_id con
     * el escalar de arriba, pero marcada insertable=false/updatable=false: no escribe la columna (el
     * escalar lo hace), solo permite NAVEGAR (task.getProject().getName()). LAZY: no se carga hasta
     * que se toca — y fuera de una sesión abierta, tocarla lanza LazyInitializationException (por eso
     * la API responde con DTOs, nunca con la entidad).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", insertable = false, updatable = false)
    private Project project;

    /**
     * Constructor NO-ARG protegido: EXCLUSIVO de JPA (rehidratación por reflexión). Nunca es un camino
     * de creación de negocio. Su existencia es obligatoria para cualquier @Entity: sin él, al arrancar
     * Hibernate lanza "No default constructor for entity: com.taskflow.model.Task".
     */
    protected Task() {
        // solo para JPA: rehidratación, nunca creación de negocio
    }

    /**
     * Constructor de REHIDRATACIÓN: reconstruye una tarea que YA existía (semilla del DataSeeder,
     * datos releídos). Valida las INVARIANTES que siempre deben cumplirse (título y proyecto), pero
     * NO la regla temporal de dueDate: una tarea vencida es un dato válido que hay que poder releer.
     */
    public Task(Long id, String title, String description, TaskStatus status,
                Priority priority, Long projectId, Long assigneeId, LocalDate dueDate)
            throws TaskValidationException {
        // Invariante 1: título obligatorio, 3-120 chars.
        if (title == null || title.isBlank()) {
            throw new TaskValidationException("El título es obligatorio (no puede ir vacío).");
        }
        if (title.length() < TITULO_MIN || title.length() > TITULO_MAX) {
            throw new TaskValidationException(
                    "El título debe tener entre " + TITULO_MIN + " y " + TITULO_MAX
                            + " caracteres; recibí " + title.length() + ": \"" + title + "\".");
        }
        // Invariante 2: una tarea no puede existir sin proyecto (regla de negocio).
        if (projectId == null) {
            throw new TaskValidationException(
                    "Una tarea no puede existir sin proyecto (projectId == null).");
        }
        this.id = id;
        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.projectId = projectId;
        this.assigneeId = assigneeId;
        this.dueDate = dueDate;
    }

    /**
     * Factory de CREACIÓN de negocio: añade la regla temporal (dueDate no en el pasado) y delega en
     * el constructor. id nace null, status nace TODO. La usan el mapper y el servicio tal cual: que
     * Task sea @Entity no cambia esta firma.
     */
    public static Task crear(String title, String description, Priority priority,
                             LocalDate dueDate, Long projectId, Long assigneeId)
            throws TaskValidationException {
        if (dueDate != null && dueDate.isBefore(LocalDate.now())) {
            throw new TaskValidationException(
                    "La fecha límite no puede estar en el pasado: " + dueDate + ".");
        }
        return new Task(null, title, description, TaskStatus.TODO, priority, projectId, assigneeId, dueDate);
    }

    // ---- Comportamiento: vive CON los datos ----

    /** true si tiene fecha, ya pasó, y la tarea aún no está terminada. */
    public boolean estaVencida() {
        return dueDate != null && dueDate.isBefore(LocalDate.now()) && status != TaskStatus.DONE;
    }

    // ---- Getters ----

    public Long getId() {
        return id;
    }

    /** Uso interno (JPA/repo) para el id autoincremental. Nadie más lo llama a mano. */
    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public Priority getPriority() {
        return priority;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Long getAssigneeId() {
        return assigneeId;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    /**
     * Navega al proyecto asociado (asociación de solo lectura). Fuera de una sesión JPA abierta puede
     * lanzar LazyInitializationException (por eso la API expone DTOs, no la entidad). En el runtime
     * nadie del camino principal lo usa; existe para NAVEGAR cuando haga falta.
     */
    public Project getProject() {
        return project;
    }

    // ---- Setters SOLO donde el dominio muta ----

    /**
     * Cambia el estado aplicando la regla de negocio: no se puede pasar a DONE una tarea sin
     * responsable (assigneeId). La regla vive AQUÍ, no en el servicio ni en el controller.
     */
    public void setStatus(TaskStatus status) throws TaskValidationException {
        if (status == TaskStatus.DONE && assigneeId == null) {
            throw new TaskValidationException(
                    "No se puede marcar como " + TaskStatus.DONE
                            + " una tarea sin responsable: \"" + title + "\".");
        }
        this.status = status;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public void setAssigneeId(Long assigneeId) {
        this.assigneeId = assigneeId;
    }

    // ---- Identidad de ENTIDAD por id (literalmente lo que hace JPA) ----

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Task otra = (Task) o;
        return Objects.equals(id, otra.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    // ---- Orden natural por prioridad (Comparable) ----

    @Override
    public int compareTo(Task otra) {
        return this.priority.compareTo(otra.priority);
    }

    @Override
    public String toString() {
        return "Task{id=" + id
                + ", title='" + title + '\''
                + ", status=" + status
                + ", priority=" + priority
                + ", assigneeId=" + (assigneeId == null ? "sin asignar" : assigneeId)
                + ", dueDate=" + (dueDate == null ? "sin fecha" : dueDate)
                + (estaVencida() ? " *VENCIDA*" : "")
                + '}';
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\src\\main\\java\\com\\taskflow\\model\\TaskStatus.java.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\main\java\com\taskflow\model\TaskStatus.java`

<details>
<summary>20 lines</summary>

```
package com.taskflow.model;

/**
 * TaskStatus — los 3 estados posibles de una tarea. Conjunto CERRADO que vigila el
 * compilador: nadie puede meter un "DONEE", como pasaría con String mágicos.
 *
 * Cada constante lleva su 'etiqueta' legible: un enum PUEDE tener campos y constructor.
 */
public enum TaskStatus {
    TODO("Por hacer"),
    IN_PROGRESS("En curso"),
    DONE("Hecha");

    private final String etiqueta;

    TaskStatus(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>16s</sub>

### `rg`

**requestMatchers|anyRequest|permitAll|authenticated**

`"requestMatchers|anyRequest|permitAll|authenticated" (src\main\java\com\taskflow\security)`

```
No matches found.

[cost: 1% used · $0.30 left]
```


---

<sub>16s</sub>

### `rg`

**ProjectNotFoundException|ErrorResponse|@ExceptionHandler**

`"ProjectNotFoundException|ErrorResponse|@ExceptionHandler" (src\main\java\com\taskflow)`

<details>
<summary>158 matches</summary>

```
[grep content: 110 matches across 6 file(s) under C:/Users/rdgzc/Documents/Academia Accenture/taskflow-copilot-isaiasrdzc/src/main/java/com/taskflow; delimited groups]

controller/TaskController.java (3 match(es)):
  4- import com.taskflow.dto.TaskResponse;
  5- import com.taskflow.dto.TaskStatusUpdateRequest;
  6: import com.taskflow.exception.ProjectNotFoundException;
  7- import com.taskflow.exception.TaskNotFoundException;
  8- import com.taskflow.exception.TaskValidationException;
  102-      * POST /projects/{projectId}/tasks — crea una tarea bajo un proyecto. 201 + header Location
  103-      * apuntando a donde el recurso SE LEE (/tasks/{id}), no a la URL de creación. @Valid dispara Bean
  104:      * Validation (400 si falla). Cableo: si el proyecto no existe -> 404 (ProjectNotFoundException).
  105-      */
  106-     @Operation(summary = "Crea una tarea dentro de un proyecto",
  111-             throws TaskValidationException {
  112-         projectService.buscarPorId(projectId)
  113:                 .orElseThrow(() -> new ProjectNotFoundException(projectId));
  114-         Task creada = taskService.crear(request, projectId);
  115-         URI location = ServletUriComponentsBuilder.fromCurrentContextPath()

dto/ErrorResponse.java (12 match(es)):
  5- 
  6- /**
  7:  * ErrorResponse — el cuerpo JSON UNIFORME de todos los errores de la API. Un solo formato
  8-  * para 400/404/422/500: nada de que cada excepción invente su respuesta.
  9-  *
  14-  *
  15-  * Alternativa: Spring trae ProblemDetail (RFC 9457) como formato estándar del mundo real; este
  16:  * proyecto usa su propio ErrorResponse para que el advice quede escrito a mano, a la vista.
  17-  */
  18: public record ErrorResponse(
  19-         Instant timestamp,
  20-         int status,

advice/GlobalExceptionHandler.java (67 match(es)):
  1- package com.taskflow.advice;
  2- 
  3: import com.taskflow.dto.ErrorResponse;
  4: import com.taskflow.exception.ProjectNotFoundException;
  5- import com.taskflow.exception.TaskNotFoundException;
  6- import com.taskflow.exception.TaskStateException;
  25-  *
  26-  * @RestControllerAdvice = @ControllerAdvice + @ResponseBody: cada método devuelve el cuerpo JSON
  27:  * directo. Cada @ExceptionHandler ataja UN tipo (o una lista de tipos) y lo traduce al ErrorResponse
  28-  * uniforme con su status. Spring elige el handler MÁS ESPECÍFICO declarado.
  29-  *
  43- 
  44-     /** 404 — recurso inexistente. Un solo handler para las dos excepciones de "no encontrado". */
  45:     @ExceptionHandler({TaskNotFoundException.class, ProjectNotFoundException.class})
  46:     public ResponseEntity<ErrorResponse> handleNotFound(RuntimeException ex) {
  47-         return construir(HttpStatus.NOT_FOUND, ex.getMessage(), List.of());
  48-     }
  53-      * Task.crear/constructor: aquí es donde "la fecha pasada da 400".
  54-      */
  55:     @ExceptionHandler(TaskValidationException.class)
  56:     public ResponseEntity<ErrorResponse> handleTaskValidation(TaskValidationException ex) {
  57-         return construir(HttpStatus.BAD_REQUEST, ex.getMessage(), List.of());
  58-     }
  63-      * feo y sin detalle, se vuelve una lista accionable de qué campo falló y por qué.
  64-      */
  65:     @ExceptionHandler(MethodArgumentNotValidException.class)
  66:     public ResponseEntity<ErrorResponse> handleBeanValidation(MethodArgumentNotValidException ex) {
  67-         List<String> errores = ex.getBindingResult().getFieldErrors().stream()
  68-                 .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
  76-      * dispara la validación (parseo != validación). Handler EXPLÍCITO de esta excepción DE Spring.
  77-      */
  78:     @ExceptionHandler(HttpMessageNotReadableException.class)
  79:     public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
  80-         return construir(HttpStatus.BAD_REQUEST, "JSON malformado o valor ilegible.", List.of());
  81-     }
  86-      * de setStatus a esta TaskStateException. Es la distinción de diseño frente al 400.
  87-      */
  88:     @ExceptionHandler(TaskStateException.class)
  89:     public ResponseEntity<ErrorResponse> handleState(TaskStateException ex) {
  90-         return construir(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage(), List.of());
  91-     }
  95-      * actual del recurso (username único). AuthService.register lanza UsernameAlreadyExistsException.
  96-      */
  97:     @ExceptionHandler(UsernameAlreadyExistsException.class)
  98:     public ResponseEntity<ErrorResponse> handleUsernameExists(UsernameAlreadyExistsException ex) {
  99-         return construir(HttpStatus.CONFLICT, ex.getMessage(), List.of());
  100-     }
  106-      * y este advice NO ve). No se filtra si falló el usuario o el password: mensaje genérico a propósito.
  107-      */
  108:     @ExceptionHandler(BadCredentialsException.class)
  109:     public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex) {
  110-         return construir(HttpStatus.UNAUTHORIZED, "Credenciales inválidas.", List.of());
  111-     }
  113-     /**
  114-      * 400 para un path variable de tipo ilegible: GET /tasks/abc (id no numérico) sin este handler da
  115:      * un 400 default sin cuerpo uniforme; aquí lo unificamos al ErrorResponse.
  116-      */
  117:     @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  118:     public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
  119-         return construir(HttpStatus.BAD_REQUEST,
  120-                 "El parámetro '" + ex.getName() + "' tiene un valor ilegible.", List.of());
  122- 
  123-     /** Fábrica del cuerpo uniforme: mismo formato para todos los status. */
  124:     private ResponseEntity<ErrorResponse> construir(HttpStatus status, String message, List<String> errors) {
  125:         ErrorResponse cuerpo = new ErrorResponse(Instant.now(), status.value(), message, errors);
  126-         return ResponseEntity.status(status).body(cuerpo);
  127-     }

controller/ProjectController.java (20 match(es)):
  5- import com.taskflow.dto.ProjectSummaryResponse;
  6- import com.taskflow.dto.TaskResponse;
  7: import com.taskflow.exception.ProjectNotFoundException;
  8- import com.taskflow.mapper.ProjectMapper;
  9- import com.taskflow.mapper.TaskMapper;
  64-     public ProjectResponse getProject(@PathVariable("id") Long id) {
  65-         Project proyecto = projectService.buscarPorId(id)
  66:                 .orElseThrow(() -> new ProjectNotFoundException(id));
  67-         return ProjectMapper.aResponse(proyecto);
  68-     }
  74-     public ProjectSummaryResponse getResumen(@PathVariable("id") Long id) {
  75-         Project proyecto = projectService.buscarPorId(id)
  76:                 .orElseThrow(() -> new ProjectNotFoundException(id));
  77-         return projectService.resumen(proyecto);
  78-     }
  90-             @RequestParam(name = "status", required = false) TaskStatus status) {   // status: opcional
  91-         projectService.buscarPorId(id)
  92:                 .orElseThrow(() -> new ProjectNotFoundException(id));
  93-         List<Task> tareas = projectService.tareasDe(id);
  94-         if (status != null) {                          // filtro opcional por estado

exception/ProjectNotFoundException.java (4 match(es)):
  2- 
  3- /**
  4:  * ProjectNotFoundException — se lanza cuando se busca un proyecto por id y NO existe. El
  5-  * GlobalExceptionHandler la mapea a 404, en el MISMO handler que TaskNotFoundException (un solo
  6:  * @ExceptionHandler con dos tipos).
  7-  *
  8-  * Gemela de TaskNotFoundException: UNCHECKED (extiende RuntimeException), guarda el id que no
  10-  * inexistente) y el cableo Task↔Project (POST /projects/{id}/tasks contra un proyecto que no existe).
  11-  */
  12: public class ProjectNotFoundException extends RuntimeException {
  13- 
  14-     private final Long id;
  15- 
  16:     public ProjectNotFoundException(Long id) {
  17-         super("No existe proyecto con id " + id + ".");
  18-         this.id = id;

service/ProjectService.java (4 match(es)):
  3- import com.taskflow.dto.ProjectRequest;
  4- import com.taskflow.dto.ProjectSummaryResponse;
  5: import com.taskflow.exception.ProjectNotFoundException;
  6- import com.taskflow.mapper.ProjectMapper;
  7- import com.taskflow.model.Project;
  23- /**
  24-  * ProjectService — la capa de negocio del lado Project. Cero HTTP aquí (el "no existe" se traduce con
  25:  * orElseThrow -> ProjectNotFoundException; el advice le pone el 404).
  26-  *
  27-  * Dos decisiones que se ven aquí:
  100-     public Project reemplazar(Long id, ProjectRequest request) {
  101-         Project actual = projectRepository.findById(id)
  102:                 .orElseThrow(() -> new ProjectNotFoundException(id));
  103-         Project reemplazo = new Project(actual.getId(), request.name(), request.description(),
  104-                 actual.getOwnerId(), actual.getCreatedAt());
  114-     public void eliminar(Long id) {
  115-         projectRepository.findById(id)
  116:                 .orElseThrow(() -> new ProjectNotFoundException(id));
  117-         tareasDe(id).forEach(t -> taskRepository.deleteById(t.getId()));   // cascada manual (la FK obliga el orden)
  118-         projectRepository.deleteById(id);

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>16s</sub>

### `rg`

**getResumen|ProjectSummaryResponse|resumen\\(|aResumen|summary|findByProjectId**

`"getResumen|ProjectSummaryResponse|resumen\(|aResumen|summary|findByProjectId" (src\main\java\com\taskflow\controller\ProjectController.java, src\main\java\com\taskflow\mapper\ProjectMapper.java, src\main\java\com\taskflow\service\ProjectService.java, src\test\java\com\taskflow\slice\ProjectSummaryControllerTest.java, src\test\java\com\taskflow\unit\ProjectSummaryServiceTest.java)`

<details>
<summary>42 matches</summary>

```
[grep content: 35 matches across 5 file(s) under C:/Users/rdgzc/Documents/Academia Accenture/taskflow-copilot-isaiasrdzc/src; delimited groups]

main/java/com/taskflow/service/ProjectService.java (7 match(es)):
  4: import com.taskflow.dto.ProjectSummaryResponse;
  30:  *   - 'tareasDe' usa la derived query taskRepository.findByProjectId(id) en vez de filtrar findAll()
  58:      * Las tareas de un proyecto, con la derived query taskRepository.findByProjectId(projectId):
  65:         return taskRepository.findByProjectId(projectId);
  69:     public ProjectSummaryResponse resumen(Project proyecto) {
  70:         List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
  78:         return ProjectMapper.aResumen(proyecto.getId(), proyecto.getName(), tareas.size(), porEstado, vencidas);

main/java/com/taskflow/controller/ProjectController.java (12 match(es)):
  5: import com.taskflow.dto.ProjectSummaryResponse;
  51:     @Operation(summary = "Lista todos los proyectos",
  61:     @Operation(summary = "Obtiene un proyecto por id",
  70:     /** GET /projects/{id}/summary — conteos por estado y tareas vencidas; 404 si no existe. */
  71:     @Operation(summary = "Resume las tareas de un proyecto",
  73:     @GetMapping("/projects/{id}/summary")
  74:     public ProjectSummaryResponse getResumen(@PathVariable("id") Long id) {
  77:         return projectService.resumen(proyecto);
  85:     @Operation(summary = "Lista las tareas de un proyecto",
  105:     @Operation(summary = "Crea un proyecto",
  119:     @Operation(summary = "Reemplaza un proyecto",
  137:     @Operation(summary = "Borra un proyecto y sus tareas",

test/java/com/taskflow/slice/ProjectSummaryControllerTest.java (6 match(es)):
  4: import com.taskflow.dto.ProjectSummaryResponse;
  39:     void getResumen_proyectoExistente_devuelve200ConCadaCampo() throws Exception {
  42:         when(projectService.resumen(any(Project.class))).thenReturn(new ProjectSummaryResponse(
  46:         mockMvc.perform(get("/projects/2/summary"))
  58:     void getResumen_proyectoInexistente_devuelve404() throws Exception {
  61:         mockMvc.perform(get("/projects/99/summary"))

test/java/com/taskflow/unit/ProjectSummaryServiceTest.java (7 match(es)):
  3: import com.taskflow.dto.ProjectSummaryResponse;
  45:         when(taskRepository.findByProjectId(2L)).thenReturn(List.of(
  51:         ProjectSummaryResponse esperado = new ProjectSummaryResponse(2L, "App Móvil", 4,
  53:         assertEquals(esperado, service.resumen(proyecto));
  58:         when(taskRepository.findByProjectId(2L)).thenReturn(List.of());
  60:         ProjectSummaryResponse esperado = new ProjectSummaryResponse(2L, "App Móvil", 0,
  62:         assertEquals(esperado, service.resumen(proyecto));

main/java/com/taskflow/mapper/ProjectMapper.java (3 match(es)):
  4: import com.taskflow.dto.ProjectSummaryResponse;
  30:     public static ProjectSummaryResponse aResumen(Long projectId, String projectName, long totalTasks,
  32:         return new ProjectSummaryResponse(projectId, projectName, totalTasks, byStatus, overdue);

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>19s</sub>

### `rg`

**anyRequest|requestMatchers|permitAll|authenticated**

`"anyRequest|requestMatchers|permitAll|authenticated" (src\main\java)`

<details>
<summary>53 matches</summary>

```
[grep content: 43 matches across 2 file(s) under C:/Users/rdgzc/Documents/Academia Accenture/taskflow-copilot-isaiasrdzc/src/main/java/com/taskflow; delimited groups]

config/SecurityConfig.java (41 match(es)):
  48- 
  49-     /**
  50-      * La SecurityFilterChain. ORDEN de los matchers: de lo específico a lo general, y
  51:      * anyRequest().authenticated() SIEMPRE al final (declararlo antes de un permitAll ->
  52-      * IllegalStateException y la app NI ARRANCA).
  53-      */
  54-     @Bean
  61-                 // CORS ANTES que todo lo demas: sin esto, un frontend servido en otro origen
  62-                 // (localhost:5173, :3000, :4200...) ni siquiera llega. El navegador manda primero
  63-                 // un OPTIONS de preflight, ese OPTIONS no lleva token, cae en
  64:                 // anyRequest().authenticated() -> 401, y el navegador cancela la peticion real.
  65-                 // El sintoma que ve quien programa el front es un error de CORS que no menciona
  66-                 // autenticacion por ningun lado. Con .cors(), Spring Security atiende el preflight
  67-                 // ANTES de la cadena de autenticacion.
  73-                         // CUALQUIER ruta mal escrita. Quien se equivocaba en una letra de la URL se
  74-                         // ponia a arreglar su login, que no era el problema. Permitiendo el dispatch
  75-                         // de ERROR, el codigo real (404) llega intacto al cliente.
  76:                         .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
  77-                         // La UI estática (index.html, register.html,
  78-                         // projects.html, project.html, help.html y sus css/js), que vive
  79:                         // en src/main/resources/static/. Sin esta línea, anyRequest()
  80:                         // .authenticated() devuelve 401 hasta para "/" y el navegador no
  81-                         // llega ni a pintar el login: la UI no se puede servir desde aquí.
  82-                         // Solo GET, y solo la raíz o rutas con extensión — el API no usa
  83-                         // extensiones, así que no hay forma de que choquen.
  84:                         .requestMatchers(HttpMethod.GET,
  85:                                 "/", "/*.html", "/css/**", "/js/**", "/favicon.ico").permitAll()
  86-                         // Público: login/registro y las herramientas de doc/consola.
  87:                         .requestMatchers("/auth/**").permitAll()
  88-                         // /info: metadatos del servicio (nombre + versión) — PÚBLICO para el smoke
  89-                         // test de un despliegue (curl http://<host>:8080/info). Sin esta línea
  90:                         // heredaría anyRequest().authenticated() -> 401 sin token, y el smoke test
  91-                         // no podría distinguir "no desplegado" de "desplegado y pidiendo login".
  92:                         .requestMatchers("/info").permitAll()
  93:                         .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
  94:                         .requestMatchers("/h2-console/**").permitAll()
  95-                         // Todo lo demás exige autenticación (sin token -> 401).
  96:                         .anyRequest().authenticated())
  97-                 // Stateless: el servidor no guarda sesión; cada request se autoexplica con su token.
  98-                 .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
  99-                 // Sin este entry point, el anónimo recibiría 403; lo forzamos a 401 JSON (la

controller/InfoController.java (2 match(es)):
  18-  * La versión vive en una constante para que el test sea determinista, sin depender de config
  19-  * externa. Cambiarla es metadato de versión, no una feature.
  20-  *
  21:  * OJO seguridad: sin la línea permitAll("/info") en SecurityConfig, este endpoint hereda
  22:  * anyRequest().authenticated() y responde 401 sin token — el curl del deploy fallaría. El test de
  23-  * integración (200 SIN token) atrapa justo ese olvido.
  24-  */
  25- @RestController

[cost: 2% used · $0.30 left]
```

</details>


---

<sub>19s</sub>

### `rg`

**@WebMvcTest|addFilters = false|unauthorized|UNAUTHORIZED|sinToken|401**

`"@WebMvcTest|addFilters = false|unauthorized|UNAUTHORIZED|sinToken|401" in *.java (src\test\java\com\taskflow)`

<details>
<summary>33 matches</summary>

```
[grep content: 25 matches across 6 file(s) under C:/Users/rdgzc/Documents/Academia Accenture/taskflow-copilot-isaiasrdzc/src/test/java/com/taskflow; delimited groups]

slice/ProjectControllerTest.java (4 match(es)):
  37:  * @WebMvcTest + @MockitoBean del service + addFilters=false + @MockitoBean del filtro JWT.
  39:  * La seguridad (owner/ADMIN en el DELETE, 401/403) NO se prueba aquí: vive en integration/SecurityRulesTest
  48: @WebMvcTest(ProjectController.class)
  49: @AutoConfigureMockMvc(addFilters = false)

slice/ProjectSummaryControllerTest.java (2 match(es)):
  25: @WebMvcTest(ProjectController.class)
  26: @AutoConfigureMockMvc(addFilters = false)

slice/TaskControllerTest.java (7 match(es)):
  43:  * @WebMvcTest. Aquí NO se levanta JPA, ni el seeder, ni la seguridad real: solo la
  47:  *   1. @WebMvcTest(TaskController.class) -> levanta SOLO la capa web de este controller.
  49:  *   3. @AutoConfigureMockMvc(addFilters = false) -> la seguridad NO se prueba en el slice: se prueba
  50:  *      donde vive, en integration/. Sin esto, el slice aplica la seguridad default de Boot y TODO da 401.
  59:  * Aquí no hay token: ningún filtro lo exige (addFilters = false).
  61: @WebMvcTest(TaskController.class)
  62: @AutoConfigureMockMvc(addFilters = false)

integration/AuthControllerTest.java (2 match(es)):
  91:     void login_passwordMalo_devuelve401() throws Exception {
  100:                 .andExpect(jsonPath("$.status").value(401));

integration/InfoControllerTest.java (3 match(es)):
  21:  * anyRequest().authenticated() y responde 401 -> el test ROJO obliga a añadir el permitAll (TDD
  35:     void getInfo_sinToken_devuelve200ConAppYVersion() throws Exception {
  36:         // SIN header Authorization: /info debe ser público (permitAll). Si falta la regla -> 401 y el test cae.

integration/SecurityRulesTest.java (7 match(es)):
  26:  * Cierra la tabla 401 vs 403 con evidencia (sin token 401; con token 200; luis no-owner 403; owner/admin
  52:      * Rutas protegidas SIN token -> 401, en un solo parametrizado. Cada ruta
  55:     @ParameterizedTest(name = "GET {0} sin token → 401")
  57:     void rutaProtegida_sinToken_devuelve401(String ruta) throws Exception {
  71:         // luis (USER) no es owner del proyecto 1 (es de ana) ni ADMIN -> 403 (NO 401: la API sabe quién es).
  93:      * JWT; el try/catch del filtro responde 401 (no 500).
  96:     void getProjects_conTokenManipulado_devuelve401() throws Exception {

[cost: 2% used · $0.30 left]
```

</details>


---

<sub>19s</sub>

### `rg`

**ProjectSummaryControllerTest|ProjectSummaryServiceTest|ProjectSummaryResponse|ProjectService.java|ProjectController.java**

`"ProjectSummaryControllerTest|ProjectSummaryServiceTest|ProjectSummaryResponse|ProjectService.java|ProjectController.java" (evidencia\dia4\summary.diff)`

<details>
<summary>30 matches</summary>

```diff
[grep content: 27 matches across 1 file(s) under C:/Users/rdgzc/Documents/Academia Accenture/taskflow-copilot-isaiasrdzc/evidencia/dia4; delimited groups]

summary.diff (27 match(es)):
  1: diff --git a/src/main/java/com/taskflow/controller/ProjectController.java b/src/main/java/com/taskflow/controller/ProjectController.java
  3: --- a/src/main/java/com/taskflow/controller/ProjectController.java
  4: +++ b/src/main/java/com/taskflow/controller/ProjectController.java
  9: +import com.taskflow.dto.ProjectSummaryResponse;
  21: +    public ProjectSummaryResponse getResumen(@PathVariable("id") Long id) {
  30: diff --git a/src/main/java/com/taskflow/dto/ProjectSummaryResponse.java b/src/main/java/com/taskflow/dto/ProjectSummaryResponse.java
  34: +++ b/src/main/java/com/taskflow/dto/ProjectSummaryResponse.java
  42: +public record ProjectSummaryResponse(
  58: +import com.taskflow.dto.ProjectSummaryResponse;
  72: +    public static ProjectSummaryResponse aResumen(Long projectId, String projectName, long totalTasks,
  74: +        return new ProjectSummaryResponse(projectId, projectName, totalTasks, byStatus, overdue);
  77: diff --git a/src/main/java/com/taskflow/service/ProjectService.java b/src/main/java/com/taskflow/service/ProjectService.java
  79: --- a/src/main/java/com/taskflow/service/ProjectService.java
  80: +++ b/src/main/java/com/taskflow/service/ProjectService.java
  85: +import com.taskflow.dto.ProjectSummaryResponse;
  109: +    public ProjectSummaryResponse resumen(Project proyecto) {
  124: diff --git a/src/test/java/com/taskflow/slice/ProjectSummaryControllerTest.java b/src/test/java/com/taskflow/slice/ProjectSummaryControllerTest.java
  128: +++ b/src/test/java/com/taskflow/slice/ProjectSummaryControllerTest.java
  133: +import com.taskflow.dto.ProjectSummaryResponse;
  156: +class ProjectSummaryControllerTest {
  171: +        when(projectService.resumen(any(Project.class))).thenReturn(new ProjectSummaryResponse(
  195: diff --git a/src/test/java/com/taskflow/unit/ProjectSummaryServiceTest.java b/src/test/java/com/taskflow/unit/ProjectSummaryServiceTest.java
  199: +++ b/src/test/java/com/taskflow/unit/ProjectSummaryServiceTest.java
  203: +import com.taskflow.dto.ProjectSummaryResponse;
  227: +class ProjectSummaryServiceTest {
  251: +        ProjectSummaryResponse esperado = new ProjectSummaryResponse(2L, "App Móvil", 4,
  260: +        ProjectSummaryResponse esperado = new ProjectSummaryResponse(2L, "App Móvil", 0,

[cost: 2% used · $0.30 left]
```

</details>


---

<sub>24s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\src\\test\\java\\com\\taskflow\\integration\\SecurityRulesTest.java.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\test\java\com\taskflow\integration\SecurityRulesTest.java`

<details>
<summary>95 lines</summary>

```
package com.taskflow.integration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SecurityRulesTest — INTEGRACIÓN: la seguridad se prueba DONDE VIVE (decisión de diseño: el
 * slice NO prueba seguridad — la prueba el contexto completo con token real). Patrón: TOKEN
 * REAL en el setup (login vía MockMvc contra los usuarios semilla) con el helper tokenDe. NO se usa
 * @WithMockUser porque brincaría el filtro JWT, justo la pieza que se quiere probar.
 *
 * Cierra la tabla 401 vs 403 con evidencia (sin token 401; con token 200; luis no-owner 403; owner/admin
 * 204), más un parametrizado de rutas protegidas sin token.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityRulesTest {

    @Autowired
    private MockMvc mockMvc;

    /** Helper: login real contra un usuario semilla; devuelve su JWT. */
    private String tokenDe(String username, String password) throws Exception {
        String body = """
                { "username": "%s", "password": "%s" }
                """.formatted(username, password);
        String json = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    /**
     * Rutas protegidas SIN token -> 401, en un solo parametrizado. Cada ruta
     * es un test independiente en el reporte; añadir una ruta protegida = añadir un string, no un método.
     */
    @ParameterizedTest(name = "GET {0} sin token → 401")
    @ValueSource(strings = {"/projects", "/tasks", "/projects/1/tasks"})
    void rutaProtegida_sinToken_devuelve401(String ruta) throws Exception {
        mockMvc.perform(get(ruta))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getProjects_conTokenDeAna_devuelve200() throws Exception {
        String token = tokenDe("ana", "ana123");
        mockMvc.perform(get("/projects").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void deleteProject_comoLuisNoOwner_devuelve403() throws Exception {
        // luis (USER) no es owner del proyecto 1 (es de ana) ni ADMIN -> 403 (NO 401: la API sabe quién es).
        String token = tokenDe("luis", "luis123");
        mockMvc.perform(delete("/projects/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteProject_comoAnaOwner_devuelve204() throws Exception {
        String token = tokenDe("ana", "ana123");
        mockMvc.perform(delete("/projects/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteProject_comoAdmin_devuelve204() throws Exception {
        String token = tokenDe("admin", "admin123");
        mockMvc.perform(delete("/projects/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    /**
     * Token MANIPULADO: se altera un carácter de la firma. El parser lanza DENTRO del filtro
     * JWT; el try/catch del filtro responde 401 (no 500).
     */
    @Test
    void getProjects_conTokenManipulado_devuelve401() throws Exception {
        String token = tokenDe("ana", "ana123");
        String[] parts = token.split("\\.");
        char[] firma = parts[2].toCharArray();
        firma[0] = (firma[0] == 'A') ? 'B' : 'A';
        String manipulado = parts[0] + "." + parts[1] + "." + new String(firma);
        mockMvc.perform(get("/projects").header("Authorization", "Bearer " + manipulado))
                .andExpect(status().isUnauthorized());
    }
}


[cost: 2% used · $0.29 left]
```

</details>


---

<sub>24s</sub>

### `view`

**view the file at C:\\Users\\rdgzc\\Documents\\Academia Accenture\\taskflow-copilot-isaiasrdzc\\src\\main\\java\\com\\taskflow\\config\\SecurityConfig.java.**

`C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\main\java\com\taskflow\config\SecurityConfig.java (lines 48-106)`

<details>
<summary>59 lines</summary>

```

    /**
     * La SecurityFilterChain. ORDEN de los matchers: de lo específico a lo general, y
     * anyRequest().authenticated() SIEMPRE al final (declararlo antes de un permitAll ->
     * IllegalStateException y la app NI ARRANCA).
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // CSRF deshabilitado: protege apps con SESIÓN/cookies (un atacante forja requests que
                // viajan con tu cookie). Con token en header no hay cookie que forjar. En una app
                // server-side con sesión NO se deshabilita.
                .csrf(csrf -> csrf.disable())
                // CORS ANTES que todo lo demas: sin esto, un frontend servido en otro origen
                // (localhost:5173, :3000, :4200...) ni siquiera llega. El navegador manda primero
                // un OPTIONS de preflight, ese OPTIONS no lleva token, cae en
                // anyRequest().authenticated() -> 401, y el navegador cancela la peticion real.
                // El sintoma que ve quien programa el front es un error de CORS que no menciona
                // autenticacion por ningun lado. Con .cors(), Spring Security atiende el preflight
                // ANTES de la cadena de autenticacion.
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .authorizeHttpRequests(auth -> auth
                        // ERROR primero, y no es un detalle: cuando Spring no encuentra un handler
                        // responde 404 y REENVIA a /error. Ese reenvio vuelve a pasar por esta cadena,
                        // /error no estaba permitido, y el resultado era un 401 "No autenticado" para
                        // CUALQUIER ruta mal escrita. Quien se equivocaba en una letra de la URL se
                        // ponia a arreglar su login, que no era el problema. Permitiendo el dispatch
                        // de ERROR, el codigo real (404) llega intacto al cliente.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        // La UI estática (index.html, register.html,
                        // projects.html, project.html, help.html y sus css/js), que vive
                        // en src/main/resources/static/. Sin esta línea, anyRequest()
                        // .authenticated() devuelve 401 hasta para "/" y el navegador no
                        // llega ni a pintar el login: la UI no se puede servir desde aquí.
                        // Solo GET, y solo la raíz o rutas con extensión — el API no usa
                        // extensiones, así que no hay forma de que choquen.
                        .requestMatchers(HttpMethod.GET,
                                "/", "/*.html", "/css/**", "/js/**", "/favicon.ico").permitAll()
                        // Público: login/registro y las herramientas de doc/consola.
                        .requestMatchers("/auth/**").permitAll()
                        // /info: metadatos del servicio (nombre + versión) — PÚBLICO para el smoke
                        // test de un despliegue (curl http://<host>:8080/info). Sin esta línea
                        // heredaría anyRequest().authenticated() -> 401 sin token, y el smoke test
                        // no podría distinguir "no desplegado" de "desplegado y pidiendo login".
                        .requestMatchers("/info").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/h2-console/**").permitAll()
                        // Todo lo demás exige autenticación (sin token -> 401).
                        .anyRequest().authenticated())
                // Stateless: el servidor no guarda sesión; cada request se autoexplica con su token.
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Sin este entry point, el anónimo recibiría 403; lo forzamos a 401 JSON (la
                // distinción 401 vs 403 depende de esto).
                .exceptionHandling(eh -> eh
                        .authenticationEntryPoint(restAuthenticationEntryPoint())
                        .accessDeniedHandler(restAccessDeniedHandler()))
                // La consola H2 se pinta en un <frame>: permitir same-origin para que no salga en blanco.
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                // Nuestro filtro JWT ANTES del de user/password: si hay Bearer válido, ya deja autenticado.

[cost: 2% used · $0.29 left]
```

</details>


---

<sub>25s</sub>

### `rg`

**@WebMvcTest|@AutoConfigureMockMvc|proyectoExistente|proyectoInexistente|resumen\_cuenta|proyectoSinTareas**

`"@WebMvcTest|@AutoConfigureMockMvc|proyectoExistente|proyectoInexistente|resumen_cuenta|proyectoSinTareas" (src\test\java\com\taskflow\slice\ProjectSummaryControllerTest.java, src\test\java\com\taskflow\unit\ProjectSummaryServiceTest.java)`

<details>
<summary>7 matches</summary>

```
C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\test\java\com\taskflow\slice\ProjectSummaryControllerTest.java:25:@WebMvcTest(ProjectController.class)
C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\test\java\com\taskflow\slice\ProjectSummaryControllerTest.java:26:@AutoConfigureMockMvc(addFilters = false)
C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\test\java\com\taskflow\slice\ProjectSummaryControllerTest.java:39:    void getResumen_proyectoExistente_devuelve200ConCadaCampo() throws Exception {
C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\test\java\com\taskflow\slice\ProjectSummaryControllerTest.java:58:    void getResumen_proyectoInexistente_devuelve404() throws Exception {
C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\test\java\com\taskflow\unit\ProjectSummaryServiceTest.java:44:    void resumen_cuentaTareasPorEstadoYVencidas() throws TaskValidationException {
C:\Users\rdgzc\Documents\Academia Accenture\taskflow-copilot-isaiasrdzc\src\test\java\com\taskflow\unit\ProjectSummaryServiceTest.java:57:    void resumen_proyectoSinTareas_devuelveContadoresEnCero() {

[cost: 2% used · $0.29 left]
```

</details>


---

<sub>35s</sub>

### Copilot

| # | Gravedad | Archivo:línea | Punto de la checklist | Qué pasa | Qué harías |
|---|---|---|---|---|---|
| 1 | Sugerencia | `ProjectSummaryControllerTest.java:26`; `SecurityRulesTest.java:57-58` | Tests | El slice desactiva los filtros y el test de seguridad existente no incluye `/projects/2/summary`, así que no hay una prueba que confirme el 401 sin token. La ruta sí queda protegida por `anyRequest().authenticated()` en la configuración actual. | Añadir la ruta al test de seguridad parametrizado. |

**Casos sin test:** `GET /projects/{id}/summary` sin token → 401.

Veredicto: APROBADO

---

<sub>Generated by [GitHub Copilot CLI](https://github.com/features/copilot/cli)</sub>
