package com.trackmyexpense.service;

import com.trackmyexpense.dto.TransactionRequest;
import com.trackmyexpense.dto.TransactionResponse;
import com.trackmyexpense.exception.InvalidRequestException;
import com.trackmyexpense.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TransactionServiceTest {

    @Autowired
    private TransactionService service;

    private TransactionRequest request(String title, String amount, String type,
                                       String category, LocalDate date) {
        TransactionRequest request = new TransactionRequest();
        request.setTitle(title);
        request.setAmount(new BigDecimal(amount));
        request.setType(type);
        request.setCategory(category);
        request.setDate(date);
        request.setDescription("Test transaction");
        return request;
    }

    @Test
    void createsAndReadsATransaction() {
        TransactionResponse created = service.create(
                request("Salary", "85000.00", "INCOME", "Salary", LocalDate.now()));

        assertThat(created.getId()).isNotNull();
        assertThat(created.getType()).isEqualTo("INCOME");
        assertThat(created.getCategoryLabel()).isEqualTo("Salary");
        assertThat(created.getAmount()).isEqualByComparingTo("85000.00");

        TransactionResponse fetched = service.findById(created.getId());
        assertThat(fetched.getTitle()).isEqualTo("Salary");
    }

    @Test
    void rejectsCategoryThatDoesNotMatchTheType() {
        assertThatThrownBy(() -> service.create(
                request("Lunch", "250.00", "INCOME", "Food", LocalDate.now())))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("cannot be used");
    }

    @Test
    void rejectsNonPositiveAmounts() {
        assertThatThrownBy(() -> service.create(
                request("Zero", "0.00", "EXPENSE", "Food", LocalDate.now())))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("greater than zero");

        assertThatThrownBy(() -> service.create(
                request("Negative", "-50.00", "EXPENSE", "Food", LocalDate.now())))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("greater than zero");
    }

    @Test
    void rejectsFutureDates() {
        assertThatThrownBy(() -> service.create(
                request("Tomorrow", "100.00", "EXPENSE", "Food", LocalDate.now().plusDays(1))))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("future");
    }

    @Test
    void filtersByTypeCategorySearchAndDateRange() {
        LocalDate today = LocalDate.now();
        service.create(request("Grocery run", "1500.00", "EXPENSE", "Food", today));
        service.create(request("Taxi ride", "300.00", "EXPENSE", "Transportation", today));
        service.create(request("Monthly salary", "85000.00", "INCOME", "Salary", today));

        assertThat(service.search(null, "INCOME", null, null, null)).hasSize(1);
        assertThat(service.search(null, null, "Food", null, null)).hasSize(1);
        assertThat(service.search("grocery", null, null, null, null)).hasSize(1);
        assertThat(service.search(null, null, null, today, today)).hasSize(3);
        assertThat(service.search(null, null, null, today.plusDays(1), null)).isEmpty();
    }

    @Test
    void rejectsAnInvalidDateRange() {
        assertThatThrownBy(() -> service.search(null, null, null,
                LocalDate.now(), LocalDate.now().minusDays(5)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("start date");
    }

    @Test
    void updatesAndDeletesATransaction() {
        TransactionResponse created = service.create(
                request("Old title", "900.00", "EXPENSE", "Shopping", LocalDate.now()));

        TransactionResponse updated = service.update(created.getId(),
                request("New title", "1200.00", "EXPENSE", "Shopping", LocalDate.now()));
        assertThat(updated.getTitle()).isEqualTo("New title");
        assertThat(updated.getAmount()).isEqualByComparingTo("1200.00");

        service.delete(created.getId());
        assertThatThrownBy(() -> service.findById(created.getId()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void acceptsCategoryLabelsIgnoringCaseAndSpaces() {
        List<TransactionResponse> all = List.of(service.create(
                request("Books", "650.00", "expense", "other expenses", LocalDate.now())));
        assertThat(all.get(0).getCategory()).isEqualTo("OTHER_EXPENSES");
    }
}
