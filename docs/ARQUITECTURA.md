# Arquitectura de TaskFlow

Esta guía presenta la estructura de la API y el recorrido de una solicitud para orientar a quienes
se incorporan al proyecto. La aplicación está organizada bajo `com.taskflow` y usa Spring Boot,
Spring MVC, Spring Security y Spring Data JPA.

## Capas y paquetes

- `com.taskflow.controller`: adaptadores HTTP. Reciben parámetros y cuerpos, validan los DTO de
  entrada, delegan el trabajo y construyen las respuestas. Por ejemplo, `TaskController` está en
  `src/main/java/com/taskflow/controller/TaskController.java`.
- `com.taskflow.service`: coordina los casos de uso y el acceso a repositorios. `TaskService` está
  en `src/main/java/com/taskflow/service/TaskService.java`.
- `com.taskflow.repository`: contratos de persistencia basados en `JpaRepository`; Spring Data
  proporciona sus implementaciones en tiempo de ejecución. `TaskRepository` está en
  `src/main/java/com/taskflow/repository/TaskRepository.java`.
- `com.taskflow.model`: entidades JPA y comportamiento del dominio. `Task` y `Project` representan
  conceptos del negocio; la entidad `Task` está en `src/main/java/com/taskflow/model/Task.java`.
- `com.taskflow.dto`: contratos de entrada y salida de la API. `TaskRequest` y `TaskResponse` están
  en `src/main/java/com/taskflow/dto/TaskRequest.java` y
  `src/main/java/com/taskflow/dto/TaskResponse.java`.
- `com.taskflow.mapper`: conversiones explícitas entre DTO y entidades. `TaskMapper` está en
  `src/main/java/com/taskflow/mapper/TaskMapper.java`.
- `com.taskflow.config` y `com.taskflow.security`: configuración de Spring Security y componentes
  para autenticación/autorización, respectivamente. Sus puntos principales son
  `src/main/java/com/taskflow/config/SecurityConfig.java`,
  `src/main/java/com/taskflow/security/JwtAuthenticationFilter.java` y
  `src/main/java/com/taskflow/security/JwtService.java`.
- `com.taskflow.advice` y `com.taskflow.exception`: manejo uniforme de errores y excepciones de la
  aplicación. `GlobalExceptionHandler` está en
  `src/main/java/com/taskflow/advice/GlobalExceptionHandler.java`.

Los controladores intercambian DTO, no entidades JPA. Esto mantiene el contrato HTTP separado del
modelo persistido y evita exponer directamente asociaciones de entidades.

## Recorrido de `POST /projects/{projectId}/tasks`

1. **Entrada HTTP y validación.** `TaskController.createTask` atiende la ruta mediante
   `@PostMapping`. Spring convierte el cuerpo JSON a `TaskRequest` y `@Valid` aplica sus restricciones
   de forma, como título no vacío, longitud de 3 a 120 caracteres y prioridad obligatoria.
2. **Comprobación del proyecto.** `TaskController.createTask` llama a
   `ProjectService.buscarPorId(projectId)` antes de crear la tarea. Si el proyecto no existe, lanza
   `ProjectNotFoundException`; el manejo global lo convierte en una respuesta 404.
3. **Creación y persistencia.** Con el proyecto existente, `TaskController.createTask` llama a
   `TaskService.crear(request, projectId)`. Dentro de ese método, `TaskMapper.aEntidadNueva`
   convierte la solicitud en entidad y `TaskRepository.save` la guarda. El `projectId` se toma de
   la ruta, no del cuerpo enviado por el cliente.
4. **Construcción del dominio.** `TaskMapper.aEntidadNueva` llama a `Task.crear`, que construye una
   tarea nueva con estado `TODO` e identificador aún no asignado, aplicando las reglas de creación
   del dominio.
5. **Persistencia en la base de datos.** `TaskRepository` extiende `JpaRepository<Task, Long>` y
   Spring Data JPA implementa el contrato. `Task` se mapea a la tabla `tasks`; la base de datos
   genera el identificador de la fila.
6. **Respuesta.** `TaskController.createTask` devuelve `201 Created` con el DTO producido por
   `TaskMapper.aResponse` y una cabecera `Location` que apunta a `/tasks/{id}`, la ruta para
   consultar el recurso.

Los errores de validación del cuerpo y las reglas de creación se traducen a 400. La excepción de
proyecto inexistente se traduce a 404. El controlador no captura esos errores localmente: los
procesa `GlobalExceptionHandler`.

## Reglas de negocio

Las reglas que definen el comportamiento de una tarea viven principalmente en `Task`, no en el
controlador ni duplicadas en el servicio. `Task.crear` valida la creación —incluida la fecha límite,
que no puede estar en el pasado— y establece el estado inicial. `Task.setStatus` protege la
transición a `DONE`: exige que exista una persona asignada. `Task.estaVencida` concentra la regla
para determinar si una tarea está vencida.

`TaskRequest` valida la forma de los datos en la frontera HTTP; no sustituye las reglas del dominio.
Por ejemplo, la fecha puede ser nula y su validez temporal depende de la operación de creación.
`TaskService` coordina y, al cambiar el estado, traduce la excepción de validación del dominio a
`TaskStateException`, que `GlobalExceptionHandler` presenta como 422.

## Seguridad con JWT

`SecurityConfig` define una cadena sin sesión de servidor (`STATELESS`) e instala
`JwtAuthenticationFilter` antes del filtro de autenticación de usuario y contraseña. Las rutas de
`/auth/**`, `/info`, Swagger, la consola H2 y los recursos estáticos indicados en la configuración
son públicos; el resto requiere autenticación.

El cliente inicia sesión en `/auth/login` y recibe un token. En las siguientes solicitudes
protegidas lo envía en la cabecera `Authorization: Bearer <token>`. `JwtAuthenticationFilter`
extrae el nombre de usuario, `JwtService` valida la firma y vigencia del token, y el filtro carga
los datos y roles del usuario para establecer la autenticación en el contexto de seguridad. Las
solicitudes sin token válido a rutas protegidas reciben 401; una identidad autenticada sin permiso
recibe 403. Un token malformado o expirado se responde como 401 directamente desde el filtro.

La configuración de autorización general está en `SecurityConfig`; las reglas que dependen de
datos del proyecto pueden aplicarse a nivel de método con `@PreAuthorize`. Por ejemplo,
`ProjectSecurity` participa en la autorización para borrar proyectos, limitándola al dueño o a un
administrador.

## Organización de las pruebas

Las pruebas se agrupan bajo `src/test/java/com/taskflow/` según el alcance:

- `unit`: pruebas rápidas sin contexto Spring. JUnit 5 y Mockito aíslan el servicio y sus
  colaboradores; por ejemplo, `src/test/java/com/taskflow/unit/TaskServiceTest.java`.
- `slice`: pruebas de una parte acotada de Spring, como MVC o JPA. Algunos ejemplos son
  `src/test/java/com/taskflow/slice/TaskControllerTest.java` y
  `src/test/java/com/taskflow/slice/TaskRepositoryTest.java`.
- `integration`: pruebas del contexto completo con `@SpringBootTest`, como
  `src/test/java/com/taskflow/integration/AuthControllerTest.java` y
  `src/test/java/com/taskflow/integration/FlujoCompletoE2ETest.java`. El perfil de pruebas usa H2.

También existe `src/test/java/com/taskflow/integration/TaskRepositoryPostgresIT.java`, que prueba
el repositorio contra PostgreSQL con Testcontainers y requiere Docker; es una prueba opcional, no
parte de la ejecución normal de `mvn test`.
