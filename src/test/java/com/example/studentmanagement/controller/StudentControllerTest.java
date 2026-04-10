package com.example.studentmanagement.controller;

import com.example.studentmanagement.entity.Student;
import com.example.studentmanagement.repository.StudentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class StudentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setup() {
        studentRepository.deleteAll();
    }

    @Test
    void testCreateStudent_Success() throws Exception {
        Student student = new Student("Alice Johnson", "alice.johnson@example.com", 20);

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(student)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("Alice Johnson"))
                .andExpect(jsonPath("$.email").value("alice.johnson@example.com"))
                .andExpect(jsonPath("$.age").value(20));
    }

    @Test
    void testCreateStudent_InvalidEmail() throws Exception {
        Student student = new Student("Bob", "bob-at-example.com", 19);

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(student)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasItem("Email must be valid")));
    }

    @Test
    void testCreateStudent_MissingName() throws Exception {
        Student student = new Student(null, "bob@example.com", 19);

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(student)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasItem("Name is mandatory")));
    }

    @Test
    void testCreateStudent_AgeBelowMinimum() throws Exception {
        Student student = new Student("Charlie", "charlie@example.com", 3);

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(student)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasItem("Age must be between 5 and 100")));
    }

    @Test
    void testCreateStudent_DuplicateEmail() throws Exception {
        Student student1 = new Student("Alice Johnson", "alice.johnson@example.com", 20);
        Student student2 = new Student("Eve", "alice.johnson@example.com", 22);

        studentRepository.save(student1);

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(student2)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasItem("Email already exists")));
    }

    @Test
    void testGetAllStudents_Empty() throws Exception {
        mockMvc.perform(get("/api/students"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void testGetAllStudents_WithData() throws Exception {
        Student student1 = new Student("Alice Johnson", "alice.johnson@example.com", 20);
        Student student2 = new Student("Bob Smith", "bob.smith@example.com", 19);
        studentRepository.save(student1);
        studentRepository.save(student2);

        mockMvc.perform(get("/api/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name", is("Alice Johnson")))
                .andExpect(jsonPath("$[1].name", is("Bob Smith")));
    }

    @Test
    void testGetStudentById_Success() throws Exception {
        Student student = new Student("Alice Johnson", "alice.johnson@example.com", 20);
        Student saved = studentRepository.save(student);

        mockMvc.perform(get("/api/students/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Alice Johnson")))
                .andExpect(jsonPath("$.email", is("alice.johnson@example.com")))
                .andExpect(jsonPath("$.age", is(20)));
    }

    @Test
    void testGetStudentById_NotFound() throws Exception {
        mockMvc.perform(get("/api/students/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", is("Student not found")));
    }

    @Test
    void testUpdateStudent_Success() throws Exception {
        Student student = new Student("Alice Johnson", "alice.johnson@example.com", 20);
        Student saved = studentRepository.save(student);

        Student updated = new Student("Alice Smith", "alice.smith@example.com", 21);

        mockMvc.perform(put("/api/students/" + saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updated)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Alice Smith")))
                .andExpect(jsonPath("$.email", is("alice.smith@example.com")))
                .andExpect(jsonPath("$.age", is(21)));
    }

    @Test
    void testUpdateStudent_InvalidEmail() throws Exception {
        Student student = new Student("David", "david@example.com", 18);
        Student saved = studentRepository.save(student);

        Student updated = new Student("David", "david-at-example.com", 18);

        mockMvc.perform(put("/api/students/" + saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updated)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasItem("Email must be valid")));
    }

    @Test
    void testUpdateStudent_MissingName() throws Exception {
        Student student = new Student("David", "david@example.com", 18);
        Student saved = studentRepository.save(student);

        Student updated = new Student(null, "david@example.com", 18);

        mockMvc.perform(put("/api/students/" + saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updated)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasItem("Name is mandatory")));
    }

    @Test
    void testUpdateStudent_NotFound() throws Exception {
        Student updated = new Student("Non Existent", "nonexistent@example.com", 22);

        mockMvc.perform(put("/api/students/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updated)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", is("Student not found")));
    }

    @Test
    void testDeleteStudent_Success() throws Exception {
        Student student = new Student("Alice Johnson", "alice.johnson@example.com", 20);
        Student saved = studentRepository.save(student);

        mockMvc.perform(delete("/api/students/" + saved.getId()))
                .andExpect(status().isNoContent());
    }

    @Test
    void testDeleteStudent_NotFound() throws Exception {
        mockMvc.perform(delete("/api/students/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", is("Student not found")));
    }
}