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

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WorkoutPlannerIntegrationTest {

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:workout_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH");
        registry.add("spring.datasource.username", () -> "sa");
        registry.add("spring.datasource.password", () -> "");
        registry.add("spring.datasource.driver-class-name", () -> "org.h2.Driver");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullUserAndAdminJourneyWorksEndToEnd() throws Exception {
        // 1. Register a new user
        String registerBody = """
                {
                  "email": "athlete@test.local",
                  "password": "Password123!",
                  "fullName": "Test Athlete"
                }
                """;
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String userToken = regJson.get("accessToken").asText();
        String refreshToken = regJson.get("refreshToken").asText();

        // 2. Refresh token & password reset flow
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());

        MvcResult forgotRes = mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"athlete@test.local\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String resetToken = objectMapper.readTree(forgotRes.getResponse().getContentAsString())
                .get("devResetToken").asText();
        assertThat(resetToken).isNotBlank();

        // 3. Update user profile & log body weight
        mockMvc.perform(put("/api/v1/profile")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "age": 28,
                                  "heightCm": 180.0,
                                  "currentWeightKg": 82.0,
                                  "targetWeightKg": 76.0,
                                  "fitnessLevel": "BEGINNER",
                                  "primaryGoal": "WEIGHT_LOSS"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bmi").value(25.3));

        mockMvc.perform(post("/api/v1/profile/body-metrics")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"weightKg\":81.2,\"notes\":\"Morning check\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weightKg").value(81.2));

        // 4. Browse categories & exercise library
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));

        MvcResult exRes = mockMvc.perform(get("/api/v1/exercises?q=Squat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Barbell Back Squat"))
                .andReturn();
        long squatId = objectMapper.readTree(exRes.getResponse().getContentAsString())
                .get("content").get(0).get("id").asLong();

        // 5. Personalized plan recommendation & enrollment
        MvcResult recRes = mockMvc.perform(post("/api/v1/plans/recommend")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").isNumber())
                .andReturn();
        long templateId = objectMapper.readTree(recRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        mockMvc.perform(post("/api/v1/plans/" + templateId + "/enroll")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"autoSchedule\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.template").value(false));

        // 6. Create custom workout
        MvcResult workoutRes = mockMvc.perform(post("/api/v1/workouts")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoryId": 1,
                                  "name": "Leg Day Power",
                                  "estimatedMinutes": 45,
                                  "difficultyLevel": "INTERMEDIATE",
                                  "exercises": [
                                    {
                                      "exerciseId": %d,
                                      "targetSets": 3,
                                      "targetReps": 8,
                                      "targetWeightKg": 100.0,
                                      "restSeconds": 90
                                    }
                                  ]
                                }
                                """.formatted(squatId)))
                .andExpect(status().isCreated())
                .andReturn();
        long workoutId = objectMapper.readTree(workoutRes.getResponse().getContentAsString()).get("id").asLong();

        // 7. Schedule workout + create reminder
        String today = LocalDate.now().toString();
        MvcResult schedRes = mockMvc.perform(post("/api/v1/schedule")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "workoutId": %d,
                                  "scheduledDate": "%s",
                                  "scheduledTime": "18:00:00",
                                  "recurrenceType": "NONE"
                                }
                                """.formatted(workoutId, today)))
                .andExpect(status().isCreated())
                .andReturn();
        long scheduleId = objectMapper.readTree(schedRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        mockMvc.perform(post("/api/v1/reminders")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "scheduledWorkoutId": %d,
                                  "remindBeforeMinutes": 30,
                                  "channel": "IN_APP"
                                }
                                """.formatted(scheduleId)))
                .andExpect(status().isCreated());

        // 8. Create fitness goal
        mockMvc.perform(post("/api/v1/goals")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "goalType": "STRENGTH",
                                  "title": "Squat 120kg",
                                  "targetExerciseId": %d,
                                  "startValue": 80,
                                  "targetValue": 120,
                                  "unit": "KG"
                                }
                                """.formatted(squatId)))
                .andExpect(status().isCreated());

        // 9. Start session, log set with rest interval, complete session -> verifies PR & schedule completion
        MvcResult sessRes = mockMvc.perform(post("/api/v1/sessions/start")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scheduledWorkoutId\":" + scheduleId + "}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode sessJson = objectMapper.readTree(sessRes.getResponse().getContentAsString());
        long sessionId = sessJson.get("id").asLong();
        long sessionExerciseId = sessJson.get("exercises").get(0).get("id").asLong();

        mockMvc.perform(post("/api/v1/sessions/" + sessionId + "/exercises/" + sessionExerciseId + "/sets")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "repsCompleted": 8,
                                  "weightKg": 120.0,
                                  "restSecondsTaken": 90,
                                  "completed": true
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/sessions/" + sessionId + "/complete")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feelingRating\":5,\"durationSecondsOverride\":2400}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.totalVolumeKg").value(960.0));

        // 10. Nutrition tracking (meal + water)
        mockMvc.perform(post("/api/v1/nutrition/meals")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "mealType": "LUNCH",
                                  "foodName": "Grilled Chicken Bowl",
                                  "calories": 650,
                                  "proteinG": 52,
                                  "carbsG": 60,
                                  "fatsG": 18
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/nutrition/water")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountMl\":500}"))
                .andExpect(status().isCreated());

        // 11. Progress Dashboard summary & analytics
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCompletedSessions").value(1))
                .andExpect(jsonPath("$.achievedGoalsCount").value(1))
                .andExpect(jsonPath("$.todaysNutrition.consumed.totalWaterMl").value(500));

        mockMvc.perform(get("/api/v1/dashboard/analytics?days=14")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recentPersonalRecords[0].maxWeightKg").value(120.0));

        // 12. Admin Dashboard security + stats
        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        MvcResult adminLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@workoutplanner.local\",\"password\":\"Admin@123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString())
                .get("accessToken").asText();

        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeExercises").value(20));
    }
}
