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
