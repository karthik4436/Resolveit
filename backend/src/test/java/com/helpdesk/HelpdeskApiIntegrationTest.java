package com.helpdesk;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.helpdesk.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {
    "spring.ai.openai.api-key=test-api-key"
})
@AutoConfigureMockMvc
@Transactional
class HelpdeskApiIntegrationTest {
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper mapper;
  @Autowired JwtService jwtService;

  // ---------- helpers ----------
  private String json(String... kv) throws Exception {
    var m = new java.util.LinkedHashMap<String, String>();
    for (int i = 0; i < kv.length; i += 2) m.put(kv[i], kv[i + 1]);
    return mapper.writeValueAsString(m);
  }

  private void register(String email) throws Exception {
    mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content(json("name", "User", "email", email, "password", "Pass1234!")))
        .andExpect(status().isCreated());
  }

  private String login(String email, String password) throws Exception {
    String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(json("email", email, "password", password)))
        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    return mapper.readTree(body).get("token").asText();
  }

  private String userToken(String email) throws Exception {
    register(email);
    return login(email, "Pass1234!");
  }

  private String adminToken() throws Exception {
    return login("admin@test.local", "AdminPass123!");
  }

  private long createTicket(String token, String title) throws Exception {
    String body = mvc.perform(post("/api/tickets").header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json("title", title, "description", "desc", "priority", "high", "category", "network")))
        .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    return mapper.readTree(body).get("id").asLong();
  }

  // ---------- registration ----------
  @Test
  void registerReturns201WithTokenAndNoPassword() throws Exception {
    mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content(json("name", "Demo", "email", "Demo@Example.com", "password", "Pass1234!")))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.token", not(nullValue())))
        .andExpect(jsonPath("$.email", is("demo@example.com")))
        .andExpect(jsonPath("$.role", is("USER")))
        .andExpect(jsonPath("$.password").doesNotExist());
  }

  @Test
  void duplicateRegistrationReturns409EvenWithDifferentCase() throws Exception {
    register("dup@example.com");
    mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content(json("name", "X", "email", "DUP@example.com", "password", "Pass1234!")))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message", is("Email is already registered")));
  }

  @Test
  void invalidRegistrationBodyReturns400() throws Exception {
    mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content(json("name", "", "email", "not-an-email", "password", "short")))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.email").exists())
        .andExpect(jsonPath("$.errors.password").exists())
        .andExpect(jsonPath("$.errors.name").exists());
  }

  @Test
  void malformedJsonReturns400() throws Exception {
    mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{not json"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void registrationCannotSelfAssignAdminRole() throws Exception {
    mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"E\",\"email\":\"evil@example.com\",\"password\":\"Pass1234!\",\"role\":\"ADMIN\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.role", is("USER")));
  }

  // ---------- login ----------
  @Test
  void loginSucceedsWithoutExistingJwt() throws Exception {
    register("l@example.com");
    mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(json("email", "l@example.com", "password", "Pass1234!")))
        .andExpect(status().isOk()).andExpect(jsonPath("$.token", not(nullValue())));
  }

  @Test
  void wrongPasswordAndUnknownEmailBothReturn401() throws Exception {
    register("w@example.com");
    mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(json("email", "w@example.com", "password", "wrong")))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message", is("Invalid email or password")));
    mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(json("email", "nobody@example.com", "password", "Pass1234!")))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message", is("Invalid email or password")));
  }

  @Test
  void staleBearerHeaderDoesNotBreakLogin() throws Exception {
    register("s@example.com");
    mvc.perform(post("/api/auth/login").header("Authorization", "Bearer garbage")
            .contentType(MediaType.APPLICATION_JSON)
            .content(json("email", "s@example.com", "password", "Pass1234!")))
        .andExpect(status().isOk());
  }

  // ---------- JWT validation / protected endpoints ----------
  @Test
  void missingTokenReturns401Not403() throws Exception {
    mvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
  }

  @Test
  void garbageTokenReturns401() throws Exception {
    mvc.perform(get("/api/tickets").header("Authorization", "Bearer garbage")).andExpect(status().isUnauthorized());
  }

  @Test
  void expiredTokenReturns401() throws Exception {
    userToken("e@example.com");
    String expired = new JwtService("test-only-secret-key-that-is-at-least-32-bytes-long", -1000).generate("e@example.com");
    mvc.perform(get("/api/tickets").header("Authorization", "Bearer " + expired)).andExpect(status().isUnauthorized());
  }

  @Test
  void tokenSignedWithWrongKeyReturns401() throws Exception {
    userToken("k@example.com");
    String forged = new JwtService("a-completely-different-secret-of-32+-bytes!!", 60000).generate("k@example.com");
    mvc.perform(get("/api/tickets").header("Authorization", "Bearer " + forged)).andExpect(status().isUnauthorized());
  }

  @Test
  void validTokenForUnknownUserReturns401() throws Exception {
    String token = jwtService.generate("ghost@example.com");
    mvc.perform(get("/api/tickets").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
  }

  // ---------- ticket CRUD ----------
  @Test
  void ticketCrudHappyPath() throws Exception {
    String t = userToken("c@example.com");
    long id = createTicket(t, "VPN down");

    mvc.perform(get("/api/tickets").header("Authorization", "Bearer " + t))
        .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].priority", is("HIGH")))
        .andExpect(jsonPath("$[0].category", is("NETWORK")))
        .andExpect(jsonPath("$[0].status", is("OPEN")))
        .andExpect(jsonPath("$[0].user").doesNotExist());

    mvc.perform(get("/api/tickets/" + id).header("Authorization", "Bearer " + t))
        .andExpect(status().isOk()).andExpect(jsonPath("$.title", is("VPN down")));

    mvc.perform(put("/api/tickets/" + id).header("Authorization", "Bearer " + t)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json("title", "VPN down v2", "description", "d2", "status", "OPEN")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.title", is("VPN down v2")))
        .andExpect(jsonPath("$.status", is("OPEN")))
        .andExpect(jsonPath("$.priority", is("HIGH")));

    mvc.perform(delete("/api/tickets/" + id).header("Authorization", "Bearer " + t)).andExpect(status().isNoContent());
    mvc.perform(get("/api/tickets/" + id).header("Authorization", "Bearer " + t)).andExpect(status().isNotFound());
  }

  @Test
  void invalidTicketBodiesReturn400() throws Exception {
    String t = userToken("v@example.com");
    mvc.perform(post("/api/tickets").header("Authorization", "Bearer " + t).contentType(MediaType.APPLICATION_JSON)
            .content(json("title", "", "description", "")))
        .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.title").exists());
    mvc.perform(post("/api/tickets").header("Authorization", "Bearer " + t).contentType(MediaType.APPLICATION_JSON)
            .content(json("title", "x", "description", "y", "priority", "URGENT!!")))
        .andExpect(status().isBadRequest());
  }

  @Test
  void usersCannotSeeModifyOrDeleteOthersTickets() throws Exception {
    String owner = userToken("o@example.com");
    String other = userToken("x@example.com");
    long id = createTicket(owner, "private");

    mvc.perform(get("/api/tickets").header("Authorization", "Bearer " + other))
        .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    mvc.perform(get("/api/tickets/" + id).header("Authorization", "Bearer " + other)).andExpect(status().isNotFound());
    mvc.perform(put("/api/tickets/" + id).header("Authorization", "Bearer " + other)
            .contentType(MediaType.APPLICATION_JSON).content(json("title", "hack", "description", "hack")))
        .andExpect(status().isNotFound());
    mvc.perform(delete("/api/tickets/" + id).header("Authorization", "Bearer " + other)).andExpect(status().isNotFound());
    mvc.perform(get("/api/tickets/" + id).header("Authorization", "Bearer " + owner)).andExpect(status().isOk());
  }

  // ---------- role-based access ----------
  @Test
  void userCannotAccessAdminEndpoints() throws Exception {
    String t = userToken("u@example.com");
    mvc.perform(get("/api/admin/tickets").header("Authorization", "Bearer " + t)).andExpect(status().isForbidden());
    mvc.perform(get("/api/admin/tickets")).andExpect(status().isUnauthorized());
  }

  @Test
  void adminSeesAllTicketsAndCanChangeStatus() throws Exception {
    String u1 = userToken("a1@example.com");
    String u2 = userToken("a2@example.com");
    long id = createTicket(u1, "t1");
    createTicket(u2, "t2");
    String admin = adminToken();

    mvc.perform(get("/api/admin/tickets").header("Authorization", "Bearer " + admin))
        .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[0].ownerEmail").exists());

    mvc.perform(put("/api/admin/tickets/" + id + "/status").header("Authorization", "Bearer " + admin)
            .contentType(MediaType.APPLICATION_JSON).content(json("status", "ESCALATED")))
        .andExpect(status().isOk()).andExpect(jsonPath("$.status", is("ESCALATED")));

    mvc.perform(put("/api/admin/tickets/" + id + "/status").header("Authorization", "Bearer " + admin)
            .contentType(MediaType.APPLICATION_JSON).content(json("status", "BOGUS")))
        .andExpect(status().isBadRequest());
    mvc.perform(put("/api/admin/tickets/999999/status").header("Authorization", "Bearer " + admin)
            .contentType(MediaType.APPLICATION_JSON).content(json("status", "OPEN")))
        .andExpect(status().isNotFound());
    mvc.perform(put("/api/admin/tickets/" + id + "/status").header("Authorization", "Bearer " + u1)
            .contentType(MediaType.APPLICATION_JSON).content(json("status", "CLOSED")))
        .andExpect(status().isForbidden());
  }

  @Test
  void employeeCannotAccessTechnicianOrAssign() throws Exception {
    String t=userToken("workflow@example.com"); long id=createTicket(t,"test");
    mvc.perform(get("/api/technician/tickets").header("Authorization","Bearer "+t)).andExpect(status().isForbidden());
    mvc.perform(put("/api/admin/tickets/"+id+"/assign/1").header("Authorization","Bearer "+t)).andExpect(status().isForbidden());
    mvc.perform(put("/api/tickets/"+id).header("Authorization","Bearer "+t).contentType(MediaType.APPLICATION_JSON).content(json("title","test","description","test","status","RESOLVED"))).andExpect(status().isBadRequest());
  }
  // ---------- CORS ----------
  @Test
  void corsPreflightAllowedForConfiguredOriginOnly() throws Exception {
    mvc.perform(options("/api/tickets").header("Origin", "http://localhost:5173")
            .header("Access-Control-Request-Method", "GET")
            .header("Access-Control-Request-Headers", "authorization"))
        .andExpect(status().isOk())
        .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    mvc.perform(options("/api/tickets").header("Origin", "http://evil.example")
            .header("Access-Control-Request-Method", "GET"))
        .andExpect(status().isForbidden());
  }
}
