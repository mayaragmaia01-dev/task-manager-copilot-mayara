package br.edu.taskmanager.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.edu.taskmanager.dto.TaskRequest;
import br.edu.taskmanager.entity.*;
import br.edu.taskmanager.exception.TaskNotFoundException;
import br.edu.taskmanager.repository.TaskRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.mockito.*;

class TaskServiceTest {
    @Mock TaskRepository repository;
    @InjectMocks TaskService service;

    @BeforeEach
    void setup() { MockitoAnnotations.openMocks(this); }

    @Test
    void shouldCreateTaskWhenInputIsValid() {
        // Arrange
        Task task = new Task("Estudar Copilot", "Laboratório", TaskStatus.PENDING, TaskPriority.MEDIUM);
        when(repository.save(any(Task.class))).thenReturn(task);
        // Act
        var result = service.create(new TaskRequest("Estudar Copilot", "Laboratório", TaskStatus.PENDING, TaskPriority.MEDIUM));
        // Assert
        assertEquals("Estudar Copilot", result.title());
        verify(repository).save(any(Task.class));
    }

    @Test
    void shouldThrowWhenTaskDoesNotExist() {
        // Arrange
        when(repository.findById(99L)).thenReturn(Optional.empty());
        // Act + Assert
        assertThrows(TaskNotFoundException.class, () -> service.findById(99L));
    }

    @Test
    void shouldDeleteExistingTask() {
        // Arrange
        Task task = new Task("Tarefa válida", "Descrição", TaskStatus.PENDING, TaskPriority.LOW);
        when(repository.findById(1L)).thenReturn(Optional.of(task));
        // Act
        service.delete(1L);
        // Assert
        verify(repository).delete(task);
    }

    @Test
    void shouldUpdateExistingTask() {
        // Arrange
        Task task = new Task("Título antigo", "Descrição", TaskStatus.PENDING, TaskPriority.LOW);
        when(repository.findById(1L)).thenReturn(Optional.of(task));
        // Act
        var result = service.update(1L, new TaskRequest("Título novo", "Nova descrição", TaskStatus.DONE, TaskPriority.LOW));
        // Assert
        assertEquals(TaskStatus.DONE, result.status());
        assertEquals("Título novo", result.title());
    }

    @Test
    void shouldThrowWhenUpdatingTaskThatDoesNotExist() {
        // Arrange
        when(repository.findById(99L)).thenReturn(Optional.empty());
        var request = new TaskRequest("Título novo", null, TaskStatus.DONE, TaskPriority.HIGH);
        // Act + Assert
        assertThrows(TaskNotFoundException.class, () -> service.update(99L, request));
    }

    @Test
    void shouldNotDeleteWhenTaskDoesNotExist() {
        // Arrange
        when(repository.findById(99L)).thenReturn(Optional.empty());
        // Act
        assertThrows(TaskNotFoundException.class, () -> service.delete(99L));
        // Assert
        verify(repository, never()).delete(any(Task.class));
    }

    // ---- Prioridade ----

    @Test
    void shouldPersistPriorityWhenCreatingTask() {
        // Arrange
        when(repository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ArgumentCaptor<Task> saved = ArgumentCaptor.forClass(Task.class);
        // Act
        var result = service.create(new TaskRequest("Revisar PR", null, TaskStatus.PENDING, TaskPriority.HIGH));
        // Assert
        verify(repository).save(saved.capture());
        assertEquals(TaskPriority.HIGH, saved.getValue().getPriority());
        assertEquals(TaskPriority.HIGH, result.priority());
    }

    @Test
    void shouldUpdatePriorityOfExistingTask() {
        // Arrange
        Task task = new Task("Estudar Copilot", "Laboratório", TaskStatus.PENDING, TaskPriority.LOW);
        when(repository.findById(1L)).thenReturn(Optional.of(task));
        // Act
        var result = service.update(1L, new TaskRequest("Estudar Copilot", "Laboratório", TaskStatus.PENDING, TaskPriority.HIGH));
        // Assert
        assertEquals(TaskPriority.HIGH, result.priority());
        assertEquals(TaskPriority.HIGH, task.getPriority());
    }

    @Test
    void shouldReturnPriorityWhenFindingById() {
        // Arrange
        Task task = new Task("Ler documentação", null, TaskStatus.IN_PROGRESS, TaskPriority.MEDIUM);
        when(repository.findById(5L)).thenReturn(Optional.of(task));
        // Act
        var result = service.findById(5L);
        // Assert
        assertEquals(TaskPriority.MEDIUM, result.priority());
        assertEquals(TaskStatus.IN_PROGRESS, result.status());
    }

    // ---- Busca por título e filtro por status ----

    @Test
    void shouldListAllTasksWhenNoFilterIsGiven() {
        // Arrange
        when(repository.findAll()).thenReturn(List.of(
            new Task("Estudar Copilot", null, TaskStatus.PENDING, TaskPriority.HIGH),
            new Task("Lavar louça", null, TaskStatus.DONE, TaskPriority.LOW)));
        // Act
        var result = service.findAll(null, null);
        // Assert
        assertEquals(2, result.size());
        verify(repository).findAll();
        verify(repository, never()).findByTitleContainingIgnoreCase(any());
        verify(repository, never()).findByStatus(any());
        verify(repository, never()).findByTitleContainingIgnoreCaseAndStatus(any(), any());
    }

    @Test
    void shouldFilterByTitleOnlyWhenStatusIsNotGiven() {
        // Arrange
        when(repository.findByTitleContainingIgnoreCase("copilot"))
            .thenReturn(List.of(new Task("Estudar Copilot", null, TaskStatus.PENDING, TaskPriority.HIGH)));
        // Act
        var result = service.findAll("copilot", null);
        // Assert
        assertEquals(1, result.size());
        assertEquals("Estudar Copilot", result.get(0).title());
        verify(repository).findByTitleContainingIgnoreCase("copilot");
        verify(repository, never()).findAll();
    }

    @Test
    void shouldTrimTitleBeforeSearching() {
        // Arrange
        when(repository.findByTitleContainingIgnoreCase("copilot")).thenReturn(List.of());
        // Act
        service.findAll("  copilot  ", null);
        // Assert
        verify(repository).findByTitleContainingIgnoreCase("copilot");
    }

    @Test
    void shouldFilterByStatusOnlyWhenTitleIsNotGiven() {
        // Arrange
        when(repository.findByStatus(TaskStatus.DONE))
            .thenReturn(List.of(new Task("Lavar louça", null, TaskStatus.DONE, TaskPriority.LOW)));
        // Act
        var result = service.findAll(null, TaskStatus.DONE);
        // Assert
        assertEquals(1, result.size());
        assertEquals(TaskStatus.DONE, result.get(0).status());
        verify(repository).findByStatus(TaskStatus.DONE);
        verify(repository, never()).findAll();
    }

    @Test
    void shouldCombineTitleAndStatusFilters() {
        // Arrange
        when(repository.findByTitleContainingIgnoreCaseAndStatus("copilot", TaskStatus.PENDING))
            .thenReturn(List.of(new Task("Estudar Copilot", null, TaskStatus.PENDING, TaskPriority.HIGH)));
        // Act
        var result = service.findAll("copilot", TaskStatus.PENDING);
        // Assert
        assertEquals(1, result.size());
        assertEquals(TaskPriority.HIGH, result.get(0).priority());
        verify(repository).findByTitleContainingIgnoreCaseAndStatus("copilot", TaskStatus.PENDING);
        verify(repository, never()).findByTitleContainingIgnoreCase(any());
        verify(repository, never()).findByStatus(any());
    }

    @Test
    void shouldIgnoreBlankTitleAndUseOnlyStatus() {
        // Arrange
        when(repository.findByStatus(TaskStatus.PENDING)).thenReturn(List.of());
        // Act
        service.findAll("   ", TaskStatus.PENDING);
        // Assert
        verify(repository).findByStatus(TaskStatus.PENDING);
        verify(repository, never()).findByTitleContainingIgnoreCaseAndStatus(any(), any());
    }

    @Test
    void shouldListAllTasksWhenTitleIsBlankAndStatusIsNotGiven() {
        // Arrange
        when(repository.findAll()).thenReturn(List.of());
        // Act
        var result = service.findAll("", null);
        // Assert
        assertTrue(result.isEmpty());
        verify(repository).findAll();
    }
}
