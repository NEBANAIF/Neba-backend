package com.neba.repository;

import com.neba.model.StockHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StockHistoryRepository extends JpaRepository<StockHistory, Long> {

    List<StockHistory> findByProductId(Long productId);

    List<StockHistory> findByType(String type);

    @Query("SELECT s FROM StockHistory s ORDER BY s.date DESC, s.time DESC")
    List<StockHistory> findAllOrderedByDate();
}