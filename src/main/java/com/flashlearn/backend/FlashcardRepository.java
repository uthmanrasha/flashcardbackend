package com.flashlearn.backend;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FlashcardRepository extends JpaRepository<Flashcard, Long> {

    List<Flashcard> findAllByOwner_IdOrderByIdAsc(Long userId);

    Optional<Flashcard> findByIdAndOwner_Id(Long id, Long userId);
}