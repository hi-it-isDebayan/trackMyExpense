package com.trackmyexpense.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trackmyexpense.dto.TransactionRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private TransactionRequest validRequest(String title, String amount, String type, String category) {
        TransactionRequest request = new TransactionRequest();
        request.setTitle(title);
        request.setAmount(new BigDecimal(amount));
        request.setType(type);
        request.setCategory(category);
        request.setDate(LocalDate.now());
        request.setDescription("Created through the REST API");
        return request;
    }

    @Test
    void fullCrudFlow() throws Exception {
        String body = objectMapper.writeValueAsString(
                validRequest("Groceries", "1250.50", "EXPENSE", "Food"));

        String createdJson = mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.categoryLabel").value("Food"))
                .andReturn().getResponse().getContentAsString();

        long id = objectMapper.readTree(createdJson).get("id").asLong();

        mockMvc.perform(get("/api/transactions").param("type", "EXPENSE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$[0].title").value("Groceries"));

        String updateBody = objectMapper.writeValueAsString(
                validRequest("Groceries and snacks", "1400.00", "EXPENSE", "Food"));
        mockMvc.perform(put("/api/transactions/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Groceries and snacks"))
                .andExpect(jsonPath("$.amount").value(1400.00));

        mockMvc.perform(delete("/api/transactions/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/transactions/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Transaction " + id + " was not found."));
    }

    @Test
    void rejectsNegativeAmountWithFieldErrors() throws Exception {
        String body = objectMapper.writeValueAsString(
                validRequest("Invalid", "-10.00", "EXPENSE", "Food"));

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amount").value("Amount must be greater than zero"));
    }

    @Test
    void rejectsMismatchedCategory() throws Exception {
        String body = objectMapper.writeValueAsString(
                validRequest("Pizza paid to me", "500.00", "INCOME", "Food"));

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("cannot be used")));
    }

    @Test
    void dashboardAndAnalyticsEndpointsRespond() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlySeries.length()").value(12));

        mockMvc.perform(get("/api/analytics/monthly"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(12));

        mockMvc.perform(get("/api/analytics/categories"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/analytics/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTransactions").exists());

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.income.length()").value(5))
                .andExpect(jsonPath("$.expense.length()").value(8));
    }

    @Test
    void returnsBadRequestForUnparseableDate() throws Exception {
        mockMvc.perform(get("/api/transactions").param("from", "not-a-date"))
                .andExpect(status().isBadRequest());
    }
}
