package com.friopar.back.notafiscal;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotaFiscalSequenceRepository extends JpaRepository<NotaFiscalSequence, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from NotaFiscalSequence s where s.serie = :serie")
    Optional<NotaFiscalSequence> findBySerieForUpdate(@Param("serie") int serie);
}
