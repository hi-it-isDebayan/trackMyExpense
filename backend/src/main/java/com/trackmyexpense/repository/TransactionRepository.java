package com.trackmyexpense.repository;

import com.trackmyexpense.dto.CategoryTotal;
import com.trackmyexpense.entity.Transaction;
import com.trackmyexpense.entity.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long>,
        JpaSpecificationExecutor<Transaction> {

    List<Transaction> findTop6ByOrderByDateDescIdDesc();

    List<Transaction> findByDateGreaterThanEqualOrderByDateAsc(LocalDate from);

    @Query("select sum(t.amount) from Transaction t where t.type = :type")
    BigDecimal sumByType(@Param("type") TransactionType type);

    @Query("select sum(t.amount) from Transaction t " +
            "where t.type = :type and t.date between :from and :to")
    BigDecimal sumByTypeBetween(@Param("type") TransactionType type,
                                @Param("from") LocalDate from,
                                @Param("to") LocalDate to);

    @Query("select new com.trackmyexpense.dto.CategoryTotal(t.category, sum(t.amount)) " +
            "from Transaction t where t.type = :type " +
            "group by t.category order by sum(t.amount) desc")
    List<CategoryTotal> sumByCategory(@Param("type") TransactionType type);

    @Query("select new com.trackmyexpense.dto.CategoryTotal(t.category, sum(t.amount)) " +
            "from Transaction t where t.type = :type and t.date between :from and :to " +
            "group by t.category order by sum(t.amount) desc")
    List<CategoryTotal> sumByCategoryBetween(@Param("type") TransactionType type,
                                             @Param("from") LocalDate from,
                                             @Param("to") LocalDate to);
}
