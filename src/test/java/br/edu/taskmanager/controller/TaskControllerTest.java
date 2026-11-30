package br.edu.taskmanager.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import br.edu.taskmanager.dto.TaskRequest;
import br.edu.taskmanager.dto.TaskResponse;
import br.edu.taskmanager.entity.TaskPriority;
import br.edu.taskmanager.entity.TaskStatus;
import br.edu.taskmanager.exception.TaskNotFoundException;
import br.edu.taskmanager.service.TaskService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TaskController.class)
class TaskControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean TaskService service;

    @Test
    void shouldReturn201WithPriorityWhenTaskIsCreated() throws Exception {
        // Arrange
        when(service.create(any(TaskRequest.class)))
            .thenReturn(new TaskResponse(1L, "Estudar Copilot", "Laboratório", TaskStatus.PENDING, TaskPriority.HIGH));
        String body = """
            {"title":"Estudar Copilot","description":"Laboratório","status":"PENDING","priority":"HIGH"}""";
        // Act + Assert
        mvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", "/api/tasks/1"))
            .andExpect(jsonPath("$.priority").value("HIGH"));
    }

    @Test
    void shouldReturn400WhenPriorityIsMissing() throws Exception {
        // Arrange
        String body = """
            {"title":"Estudar Copilot","status":"PENDING"}""";
        // Act + Assert
        mvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Dados inválidos"))
            .andExpect(jsonPath("$.errors.priority").exists());
        verify(service, never()).create(any(TaskRequest.class));
    }

    @Test
    void shouldReturn400WhenPriorityIsNotAllowed() throws Exception {
        // Arrange
        String body = """
            {"title":"Estudar Copilot","status":"PENDING","priority":"URGENT"}""";
        // Act + Assert
        mvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.errors.priority", containsString("LOW, MEDIUM, HIGH")));
        verify(service, never()).create(any(TaskRequest.class));
    }

    @Test
    void shouldReturn400WhenTitleIsTooShort() throws Exception {
        // Arrange
        String body = """
            {"title":"ab","status":"PENDING","priority":"LOW"}""";
        // Act + Assert
        mvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.title").exists());
        verify(service, never()).create(any(TaskRequest.class));
    }

    @Test
    void shouldReturn400WhenPriorityIsRemovedOnUpdate() throws Exception {
        // Arrange
        String body = """
            {"title":"Estudar Copilot","status":"DONE"}""";
        // Act + Assert
        mvc.perform(put("/api/tasks/1").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.priority").exists());
        verify(service, never()).update(any(), any(TaskRequest.class));
    }

    @Test
    void shouldReturn404AsJsonWhenTaskDoesNotExist() throws Exception {
        // Arrange
        when(service.findById(99L)).thenThrow(new TaskNotFoundException(99L));
        // Act + Assert
        mvc.perform(get("/api/tasks/99"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message").value("Tarefa não encontrada: 99"));
    }

    // ---- Busca por título e filtro por status ----

    @Test
    void shouldPassTitleAndStatusFiltersToService() throws Exception {
        // Arrange
        when(service.findAll("copilot", TaskStatus.PENDING)).thenReturn(List.of(
            new TaskResponse(1L, "Estudar Copilot", null, TaskStatus.PENDING, TaskPriority.HIGH)));
        // Act + Assert
        mvc.perform(get("/api/tasks").param("title", "copilot").param("status", "PENDING"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].title").value("Estudar Copilot"));
        verify(service).findAll("copilot", TaskStatus.PENDING);
    }

    @Test
    void shouldAcceptTitleFilterAlone() throws Exception {
        // Arrange
        when(service.findAll("copilot", null)).thenReturn(List.of());
        // Act + Assert
        mvc.perform(get("/api/tasks").param("title", "copilot"))
            .andExpect(status().isOk());
        verify(service).findAll("copilot", null);
    }

    @Test
    void shouldAcceptStatusFilterAlone() throws Exception {
        // Arrange
        when(service.findAll(null, TaskStatus.DONE)).thenReturn(List.of());
        // Act + Assert
        mvc.perform(get("/api/tasks").param("status", "DONE"))
            .andExpect(status().isOk());
        verify(service).findAll(null, TaskStatus.DONE);
    }

    @Test
    void shouldListWithoutFilters() throws Exception {
        // Arrange
        when(service.findAll(null, null)).thenReturn(List.of());
        // Act + Assert
        mvc.perform(get("/api/tasks"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));
        verify(service).findAll(null, null);
    }

    @Test
    void shouldReturn400WhenStatusFilterIsInvalid() throws Exception {
        // Act + Assert
        mvc.perform(get("/api/tasks").param("status", "FINISHED"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Parâmetro inválido: status"))
            .andExpect(jsonPath("$.errors.status", containsString("PENDING, IN_PROGRESS, DONE")));
        verify(service, never()).findAll(any(), any());
    }
}
