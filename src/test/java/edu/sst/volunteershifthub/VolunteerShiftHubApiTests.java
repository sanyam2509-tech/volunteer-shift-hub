package edu.sst.volunteershifthub;

import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class VolunteerShiftHubApiTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private VolunteerShiftRepository volunteerShiftRepository;

    @Autowired
    private OrganizerProfileRepository organizerProfileRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        volunteerShiftRepository.deleteAll();
        organizerProfileRepository.deleteAll();
    }

    @Test
    void sampleWalkthrough_createSearchAndRetrieveByOwner() throws Exception {
        // 1. Create River Cleanup Collective
        String profileBody = """
                {
                  "organizationName": "River Cleanup Collective",
                  "email": "river-team@example.test",
                  "mission": "Organizes riverside cleanups",
                  "causes": ["environment"]
                }
                """;

        MvcResult profileResult = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.organizationName", is("River Cleanup Collective")))
                .andExpect(jsonPath("$.email", is("river-team@example.test")))
                .andExpect(jsonPath("$.mission", is("Organizes riverside cleanups")))
                .andExpect(jsonPath("$.causes[0]", is("environment")))
                .andReturn();

        JsonNode profileJson = objectMapper.readTree(profileResult.getResponse().getContentAsString());
        long ownerId = profileJson.get("id").asLong();

        // 2. Create Riverside sorting shift under that profile
        String shiftBody = """
                {
                  "title": "Riverside sorting shift",
                  "description": "Saturday 09:00 at the east entrance",
                  "causeTags": ["cleanup"],
                  "ownerId": %d
                }
                """.formatted(ownerId);

        MvcResult shiftResult = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(shiftBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.title", is("Riverside sorting shift")))
                .andExpect(jsonPath("$.description", is("Saturday 09:00 at the east entrance")))
                .andExpect(jsonPath("$.causeTags[0]", is("cleanup")))
                .andExpect(jsonPath("$.ownerId", is((int) ownerId)))
                .andReturn();

        JsonNode shiftJson = objectMapper.readTree(shiftResult.getResponse().getContentAsString());
        long shiftId = shiftJson.get("id").asLong();

        // 3. Find each record by mixed-case tag
        mockMvc.perform(get("/api/profiles/search").param("tag", "EnViRoNmEnT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) ownerId)));

        mockMvc.perform(get("/api/listings/search").param("tag", "ClEaNuP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) shiftId)));

        // Partial tag must NOT match
        mockMvc.perform(get("/api/profiles/search").param("tag", "environ"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 4. Retrieve listing through its owner
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) shiftId)))
                .andExpect(jsonPath("$[0].ownerId", is((int) ownerId)));
    }

    @Test
    void organizerProfile_replacePatchAndExplicitNullHandling() throws Exception {
        long profileId = createProfile("Green Hands", "green@example.test", "Urban gardens", "[\"environment\", \"gardening\"]");

        // GET list and by ID
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.organizationName", is("Green Hands")));

        // PUT replaces full editable state and preserves ID
        String putBody = """
                {
                  "organizationName": "Green Hands Foundation",
                  "email": "contact@greenhands.test",
                  "mission": "Community gardening and composting",
                  "causes": ["sustainability", "composting"]
                }
                """;

        mockMvc.perform(put("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) profileId)))
                .andExpect(jsonPath("$.organizationName", is("Green Hands Foundation")))
                .andExpect(jsonPath("$.email", is("contact@greenhands.test")))
                .andExpect(jsonPath("$.mission", is("Community gardening and composting")))
                .andExpect(jsonPath("$.causes", containsInAnyOrder("sustainability", "composting")));

        // PATCH updates one field and explicit null preserves other fields
        String patchBody = """
                {
                  "mission": "Updated mission only",
                  "email": null,
                  "causes": null
                }
                """;

        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) profileId)))
                .andExpect(jsonPath("$.organizationName", is("Green Hands Foundation")))
                .andExpect(jsonPath("$.email", is("contact@greenhands.test")))
                .andExpect(jsonPath("$.mission", is("Updated mission only")))
                .andExpect(jsonPath("$.causes", containsInAnyOrder("sustainability", "composting")));
    }

    @Test
    void volunteerShift_replacePatchAndExplicitNullHandling() throws Exception {
        long owner1 = createProfile("Org One", "org1@example.test", "Mission 1", "[\"food\"]");
        long owner2 = createProfile("Org Two", "org2@example.test", "Mission 2", "[\"shelter\"]");

        long shiftId = createShift("Food Pantry Prep", "Sunday 10:00 at Main Hall", "[\"food\", \"logistics\"]", owner1);

        // GET list and by ID
        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/listings/{id}", shiftId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Food Pantry Prep")));

        // PUT replaces full state and reassigns owner
        String putBody = """
                {
                  "title": "Shelter Supply Intake",
                  "description": "Monday 14:00 at Loading Dock B",
                  "causeTags": ["shelter", "intake"],
                  "ownerId": %d
                }
                """.formatted(owner2);

        mockMvc.perform(put("/api/listings/{id}", shiftId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) shiftId)))
                .andExpect(jsonPath("$.title", is("Shelter Supply Intake")))
                .andExpect(jsonPath("$.ownerId", is((int) owner2)));

        // PATCH updates title only; explicit null preserves description, causeTags, ownerId
        String patchBody = """
                {
                  "title": "Shelter Supply Intake (Evening)",
                  "description": null,
                  "causeTags": null,
                  "ownerId": null
                }
                """;

        mockMvc.perform(patch("/api/listings/{id}", shiftId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) shiftId)))
                .andExpect(jsonPath("$.title", is("Shelter Supply Intake (Evening)")))
                .andExpect(jsonPath("$.description", is("Monday 14:00 at Loading Dock B")))
                .andExpect(jsonPath("$.causeTags", containsInAnyOrder("shelter", "intake")))
                .andExpect(jsonPath("$.ownerId", is((int) owner2)));
    }

    @Test
    void errorCases_validationMissingRecordsAndDuplicateEmail() throws Exception {
        long ownerId = createProfile("River Team", "river@example.test", "Cleanups", "[\"water\"]");
        long otherId = createProfile("Park Team", "park@example.test", "Parks", "[\"parks\"]");

        // 409 Conflict on duplicate email (case-insensitive) during POST
        String dupCreate = """
                {
                  "organizationName": "Another River Team",
                  "email": "RIVER@EXAMPLE.TEST",
                  "mission": "Duplicate email test",
                  "causes": ["water"]
                }
                """;
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dupCreate))
                .andExpect(status().isConflict());

        // 409 Conflict on duplicate email during PATCH
        mockMvc.perform(patch("/api/profiles/{id}", otherId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"river@example.test\"}"))
                .andExpect(status().isConflict());

        // 400 Bad Request on invalid profile input
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"organizationName\": \"\", \"email\": \"not-an-email\", \"mission\": \"\", \"causes\": []}"))
                .andExpect(status().isBadRequest());

        // 400 Bad Request on blank search tag
        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings/search").param("tag", ""))
                .andExpect(status().isBadRequest());

        // 404 Not Found on missing profile and missing listing
        mockMvc.perform(get("/api/profiles/99999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/99999"))
                .andExpect(status().isNotFound());

        // 404 Not Found when listing by unknown owner
        mockMvc.perform(get("/api/listings/by-owner/99999"))
                .andExpect(status().isNotFound());

        // 200 OK with empty array when existing owner has no listings
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 404 Not Found when creating listing for unknown owner
        String unknownOwnerShift = """
                {
                  "title": "Orphan Shift",
                  "description": "No valid owner",
                  "causeTags": ["cleanup"],
                  "ownerId": 99999
                }
                """;
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unknownOwnerShift))
                .andExpect(status().isNotFound());
    }

    private long createProfile(String name, String email, String mission, String causesJsonArray) throws Exception {
        String body = """
                {
                  "organizationName": "%s",
                  "email": "%s",
                  "mission": "%s",
                  "causes": %s
                }
                """.formatted(name, email, mission, causesJsonArray);

        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createShift(String title, String description, String tagsJsonArray, long ownerId) throws Exception {
        String body = """
                {
                  "title": "%s",
                  "description": "%s",
                  "causeTags": %s,
                  "ownerId": %d
                }
                """.formatted(title, description, tagsJsonArray, ownerId);

        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
