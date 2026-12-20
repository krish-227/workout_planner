package com.workoutplanner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FrontendAdapterIntegrationTest {

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:workout_adapter_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH");
        registry.add("spring.datasource.username", () -> "sa");
        registry.add("spring.datasource.password", () -> "");
        registry.add("spring.datasource.driver-class-name", () -> "org.h2.Driver");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void frontendContractEndpointsWorkWithPostgresCompatibleSchema() throws Exception {
        // 1. Unauthorized returns JSON { message }
        mockMvc.perform(get("/api/progress/summary"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication required"));

        // 2. Login as seeded Alex Mercer -> { token, user }
        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alex@example.com\",\"password\":\"Demo@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("alex@example.com"))
                .andReturn();

        String token = objectMapper.readTree(loginRes.getResponse().getContentAsString()).get("token").asText();

        // 3. Progress summary -> KPIs + 4-week volumeData
        mockMvc.perform(get("/api/progress/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionsCompleted").value(15))
                .andExpect(jsonPath("$.volumeData.length()").value(4))
                .andExpect(jsonPath("$.volumeData[0].week").value("W1"));

        // 4. Exercises catalog & group filter
        mockMvc.perform(get("/api/exercises?group=Legs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].group").value("Legs"));

        // 5. Plans list & activate
        mockMvc.perform(get("/api/plans")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id=='ppl')]").exists());

        mockMvc.perform(post("/api/plans/activate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"planId\":\"ppl\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activePlanId").value("ppl"));

        // 6. Save custom workout with frontend string array format
        mockMvc.perform(post("/api/workouts/custom")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Friday Upper Finisher",
                                  "exercises": [
                                    "Incline Dumbbell Press — 4x10 (90s rest)",
                                    "Weighted Pull-Ups — 3x8 (120s rest)"
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Friday Upper Finisher"));

        // 7. Active session sets & toggle
        MvcResult setsRes = mockMvc.perform(get("/api/sessions/active")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andReturn();
        long setId = objectMapper.readTree(setsRes.getResponse().getContentAsString()).get(2).get("id").asLong();

        mockMvc.perform(patch("/api/sessions/active/sets/" + setId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"done\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.done").value(true));

        // 8. Goals & Reminders patch
        MvcResult goalsRes = mockMvc.perform(get("/api/goals")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        long goalId = objectMapper.readTree(goalsRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        mockMvc.perform(patch("/api/goals/" + goalId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"current\":6800}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.current").value(6800));

        MvcResult remRes = mockMvc.perform(get("/api/reminders")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        long reminderId = objectMapper.readTree(remRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        mockMvc.perform(patch("/api/reminders/" + reminderId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        // 9. Add active set, schedule item, meal, water, and update profile
        MvcResult addedSetRes = mockMvc.perform(post("/api/sessions/active/sets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Barbell Back Squat\",\"weight\":\"100 kg\",\"reps\":\"5\",\"restSec\":150}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Barbell Back Squat"))
                .andReturn();
        long addedSetId = objectMapper.readTree(addedSetRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/sessions/active/sets/" + addedSetId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        MvcResult schedRes = mockMvc.perform(post("/api/schedule")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"session\":\"Saturday Conditioning\",\"time\":\"09:00 AM\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.session").value("Saturday Conditioning"))
                .andReturn();
        long schedId = objectMapper.readTree(schedRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/schedule/" + schedId + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Completed"));

        mockMvc.perform(post("/api/diet/meals")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mealType\":\"SNACK\",\"foodName\":\"Protein Shake\",\"calories\":220,\"proteinG\":30,\"carbsG\":8,\"fatsG\":3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.meals[?(@.foodName=='Protein Shake')]").exists());

        mockMvc.perform(post("/api/diet/water")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountMl\":500}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.waterMl").value(500));

        mockMvc.perform(put("/api/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Alex Mercer\",\"preferredUnit\":\"METRIC\",\"defaultRestSeconds\":120}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultRestSeconds").value(120));
    }
}
