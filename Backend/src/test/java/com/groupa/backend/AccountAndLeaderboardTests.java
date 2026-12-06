package com.groupa.backend;

import com.groupa.backend.repository.LeaderBoardRepository;
import com.groupa.backend.repository.PlayerAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class AccountAndLeaderboardTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private LeaderBoardRepository leaderBoardRepository;

    @Autowired
    private PlayerAccountRepository playerAccountRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        leaderBoardRepository.deleteAll();
        playerAccountRepository.deleteAll();
    }

    @Test
    void registerCreatesAccountAndRejectsCaseInsensitiveDuplicate() throws Exception {
        mockMvc.perform(post("/api/accounts/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"Kimi\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.username", is("Kimi")))
            .andExpect(jsonPath("$.highScore", nullValue()));

        mockMvc.perform(post("/api/accounts/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"kimi\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void registerRejectsInvalidUsernames() throws Exception {
        mockMvc.perform(post("/api/accounts/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"a\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").exists());

        mockMvc.perform(post("/api/accounts/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"bad name!\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").exists());

        mockMvc.perform(post("/api/accounts/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"   \"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void loginReturnsAccountFastestTimeAnd404WhenMissing() throws Exception {
        mockMvc.perform(post("/api/accounts/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"nobody\"}"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error").exists());

        mockMvc.perform(post("/api/accounts/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"Rana_01\"}"))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/scores")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"playerName\":\"Rana_01\",\"point\":185}"))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/accounts/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"rana_01\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.username", is("Rana_01")))
            .andExpect(jsonPath("$.highScore", is(185)));
    }

    @Test
    void leaderboardKeepsFastestTimePerUserAndSortsAscending() throws Exception {
        mockMvc.perform(post("/api/accounts/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"Alice\"}"))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/accounts/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"Bob\"}"))
            .andExpect(status().isCreated());

        // First completion creates Alice's row (240s)
        mockMvc.perform(post("/api/scores")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"playerName\":\"Alice\",\"point\":240}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.playerName", is("Alice")))
            .andExpect(jsonPath("$.point", is(240)))
            .andExpect(jsonPath("$.submittedPoint", is(240)))
            .andExpect(jsonPath("$.personalBestUpdated", is(true)));

        // Slower time does not overwrite Alice's personal best
        mockMvc.perform(post("/api/scores")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"playerName\":\"alice\",\"point\":300}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.playerName", is("Alice")))
            .andExpect(jsonPath("$.point", is(240)))
            .andExpect(jsonPath("$.submittedPoint", is(300)))
            .andExpect(jsonPath("$.personalBestUpdated", is(false)));

        // Equal time does not overwrite Alice's personal best
        mockMvc.perform(post("/api/scores")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"playerName\":\"Alice\",\"point\":240}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.playerName", is("Alice")))
            .andExpect(jsonPath("$.point", is(240)))
            .andExpect(jsonPath("$.submittedPoint", is(240)))
            .andExpect(jsonPath("$.personalBestUpdated", is(false)));

        // Faster time updates Alice's single row in-place (150s)
        mockMvc.perform(post("/api/scores")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"playerName\":\"Alice\",\"point\":150}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.playerName", is("Alice")))
            .andExpect(jsonPath("$.point", is(150)))
            .andExpect(jsonPath("$.submittedPoint", is(150)))
            .andExpect(jsonPath("$.personalBestUpdated", is(true)));

        // Bob submits a faster time (120s)
        mockMvc.perform(post("/api/scores")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"playerName\":\"Bob\",\"point\":120}"))
            .andExpect(status().isCreated());

        // Leaderboard should contain only 2 rows sorted ascending: Bob (120s), then Alice (150s)
        mockMvc.perform(get("/api/scores/leaderboard?limit=10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[0].playerName", is("Bob")))
            .andExpect(jsonPath("$[0].point", is(120)))
            .andExpect(jsonPath("$[1].playerName", is("Alice")))
            .andExpect(jsonPath("$[1].point", is(150)));
    }

    @Test
    void usernamesWithSpacesWorkAcrossRegisterLoginAndLeaderboard() throws Exception {
        mockMvc.perform(post("/api/accounts/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"Kim Ji Soo\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.username", is("Kim Ji Soo")));

        mockMvc.perform(post("/api/accounts/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"kim   ji soo\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error").exists());

        mockMvc.perform(post("/api/scores")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"playerName\":\"kim ji soo\",\"point\":142}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.playerName", is("Kim Ji Soo")))
            .andExpect(jsonPath("$.point", is(142)));

        mockMvc.perform(post("/api/accounts/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"Kim Ji Soo\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.username", is("Kim Ji Soo")))
            .andExpect(jsonPath("$.highScore", is(142)));

        mockMvc.perform(get("/api/scores/leaderboard?limit=10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].playerName", is("Kim Ji Soo")))
            .andExpect(jsonPath("$[0].point", is(142)));
    }

    @Test
    void healthEndpointReturnsOk() throws Exception {
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(content().string("OK"));
    }

    @Test
    void deleteScoreEndpointIsDisabled() throws Exception {
        mockMvc.perform(delete("/api/scores/00000000-0000-0000-0000-000000000000"))
            .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void leaderboardClampsInvalidAndLargeLimits() throws Exception {
        mockMvc.perform(post("/api/scores")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"playerName\":\"ClampPlayer\",\"point\":95}"))
            .andExpect(status().isCreated());

        mockMvc.perform(get("/api/scores/leaderboard?limit=0"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/scores/leaderboard?limit=-5"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/scores/leaderboard?limit=500"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void createScoreRejectsMissingBody() throws Exception {
        mockMvc.perform(post("/api/scores")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").exists());
    }
}
