package com.campus.lending.repository;

import com.campus.lending.model.EquipmentItem;
import com.campus.lending.model.LoanStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EquipmentItemRepository extends JpaRepository<EquipmentItem, Long> {
    boolean existsByAssetTagIgnoreCase(String assetTag);
    boolean existsByAssetTagIgnoreCaseAndIdNot(String assetTag, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM EquipmentItem e WHERE e.id = :id")
    Optional<EquipmentItem> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT e FROM EquipmentItem e JOIN FETCH e.category WHERE e.id = :id")
    Optional<EquipmentItem> findDetailedById(@Param("id") Long id);

    @Query("SELECT e FROM EquipmentItem e JOIN FETCH e.category WHERE e.retired = false ORDER BY e.id ASC")
    List<EquipmentItem> findAllActive();

    @Query("SELECT e FROM EquipmentItem e JOIN FETCH e.category c WHERE e.retired = false AND c.id = :categoryId ORDER BY e.id ASC")
    List<EquipmentItem> findActiveByCategory(@Param("categoryId") Long categoryId);

    @Query("""
        SELECT e FROM EquipmentItem e
        JOIN FETCH e.category
        WHERE e.retired = false
          AND NOT EXISTS (
              SELECT l FROM LoanRequest l
              WHERE l.item.id = e.id
                AND l.status IN :blockingStatuses
                AND l.startDate <= :endDate
                AND l.endDate >= :startDate
          )
        ORDER BY e.id ASC
        """)
    List<EquipmentItem> findAvailableForDates(@Param("startDate") LocalDate startDate,
                                              @Param("endDate") LocalDate endDate,
                                              @Param("blockingStatuses") Collection<LoanStatus> blockingStatuses);

    @Query("""
        SELECT e FROM EquipmentItem e
        JOIN FETCH e.category c
        WHERE e.retired = false
          AND c.id = :categoryId
          AND NOT EXISTS (
              SELECT l FROM LoanRequest l
              WHERE l.item.id = e.id
                AND l.status IN :blockingStatuses
                AND l.startDate <= :endDate
                AND l.endDate >= :startDate
          )
        ORDER BY e.id ASC
        """)
    List<EquipmentItem> findAvailableByCategoryAndDates(@Param("categoryId") Long categoryId,
                                                        @Param("startDate") LocalDate startDate,
                                                        @Param("endDate") LocalDate endDate,
                                                        @Param("blockingStatuses") Collection<LoanStatus> blockingStatuses);
}
