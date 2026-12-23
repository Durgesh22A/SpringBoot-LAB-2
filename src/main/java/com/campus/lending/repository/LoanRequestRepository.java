package com.campus.lending.repository;

import com.campus.lending.model.LoanRequest;
import com.campus.lending.model.LoanStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LoanRequestRepository extends JpaRepository<LoanRequest, Long> {

    @Query("SELECT l.item.id FROM LoanRequest l WHERE l.id = :id")
    Optional<Long> findItemIdById(@Param("id") Long id);

    @Query("SELECT l FROM LoanRequest l JOIN FETCH l.student JOIN FETCH l.item i JOIN FETCH i.category WHERE l.id = :id")
    Optional<LoanRequest> findDetailedById(@Param("id") Long id);

    @Query("SELECT l FROM LoanRequest l JOIN FETCH l.student JOIN FETCH l.item i JOIN FETCH i.category WHERE l.student.id = :studentId ORDER BY l.createdAt DESC")
    List<LoanRequest> findByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT l FROM LoanRequest l JOIN FETCH l.student JOIN FETCH l.item i JOIN FETCH i.category ORDER BY l.createdAt DESC")
    List<LoanRequest> findAllDetailed();

    @Query("""
        SELECT COUNT(l) > 0 FROM LoanRequest l
        WHERE l.item.id = :itemId
          AND l.id <> :excludeLoanId
          AND l.status IN :blockingStatuses
          AND l.startDate <= :endDate
          AND l.endDate >= :startDate
        """)
    boolean existsOverlappingLoan(@Param("itemId") Long itemId,
                                  @Param("excludeLoanId") Long excludeLoanId,
                                  @Param("blockingStatuses") Collection<LoanStatus> blockingStatuses,
                                  @Param("startDate") LocalDate startDate,
                                  @Param("endDate") LocalDate endDate);

    boolean existsByItemIdAndStatusAndIdNot(Long itemId, LoanStatus status, Long excludeLoanId);
}
