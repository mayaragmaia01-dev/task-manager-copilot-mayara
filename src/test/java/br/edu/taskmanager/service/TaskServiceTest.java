package br.edu.taskmanager.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.edu.taskmanager.dto.TaskRequest;
import br.edu.taskmanager.entity.*;
import br.edu.taskmanager.exception.TaskNotFoundException;
import br.edu.taskmanager.repository.TaskRepository;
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
}
