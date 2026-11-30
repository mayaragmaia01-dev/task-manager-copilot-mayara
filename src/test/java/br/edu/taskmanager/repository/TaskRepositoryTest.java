package br.edu.taskmanager.repository;

import static org.junit.jupiter.api.Assertions.*;

import br.edu.taskmanager.entity.Task;
import br.edu.taskmanager.entity.TaskPriority;
import br.edu.taskmanager.entity.TaskStatus;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

/** Executa as consultas derivadas contra o H2 para provar o comportamento real do banco. */
@DataJpaTest
class TaskRepositoryTest {
    @Autowired TaskRepository repository;

    @BeforeEach
    void seed() {
        repository.saveAll(List.of(
            new Task("Estudar Copilot", "Laboratório", TaskStatus.PENDING, TaskPriority.HIGH),
            new Task("Revisar instruções do COPILOT", null, TaskStatus.DONE, TaskPriority.MEDIUM),
            new Task("Lavar louça", null, TaskStatus.PENDING, TaskPriority.LOW)));
    }

    @Test
    void shouldFindByTitleIgnoringCase() {
        // Act
        List<Task> result = repository.findByTitleContainingIgnoreCase("copilot");
        // Assert
        assertEquals(2, result.size());
        assertTrue(result.stream().allMatch(t -> t.getTitle().toLowerCase().contains("copilot")));
    }

    @Test
    void shouldFindByPartialTitle() {
        // Act
        List<Task> result = repository.findByTitleContainingIgnoreCase("VAR LOU");
        // Assert
        assertEquals(1, result.size());
        assertEquals("Lavar louça", result.get(0).getTitle());
    }

    @Test
    void shouldFindByStatus() {
        // Act
        List<Task> result = repository.findByStatus(TaskStatus.PENDING);
        // Assert
        assertEquals(2, result.size());
        assertTrue(result.stream().allMatch(t -> t.getStatus() == TaskStatus.PENDING));
    }

    @Test
    void shouldFindByTitleAndStatusTogether() {
        // Act
        List<Task> result = repository.findByTitleContainingIgnoreCaseAndStatus("Copilot", TaskStatus.PENDING);
        // Assert
        assertEquals(1, result.size());
        assertEquals("Estudar Copilot", result.get(0).getTitle());
        assertEquals(TaskPriority.HIGH, result.get(0).getPriority());
    }

    @Test
    void shouldReturnEmptyWhenNothingMatches() {
        // Act
        List<Task> result = repository.findByTitleContainingIgnoreCaseAndStatus("copilot", TaskStatus.IN_PROGRESS);
        // Assert
        assertTrue(result.isEmpty());
    }
}
