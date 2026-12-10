package com.example.stock.repository;

import com.example.stock.model.Entrepot;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EntrepotRepository extends JpaRepository<Entrepot, Long> {

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);
}
