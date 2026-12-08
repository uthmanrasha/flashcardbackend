package com.flashlearn.backend;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class FlashcardController {

    private final FlashcardRepository flashcardRepository;
    private final AppUserRepository userRepository;

    public FlashcardController(
            FlashcardRepository flashcardRepository,
            AppUserRepository userRepository
    ) {
        this.flashcardRepository = flashcardRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/flashcards")
    public List<FlashcardResponse> getFlashcards(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = getUserId(jwt);

        return flashcardRepository.findAllByOwner_IdOrderByIdAsc(userId)
                .stream()
                .map(FlashcardResponse::from)
                .toList();
    }

    @PostMapping("/flashcards")
    public ResponseEntity<FlashcardResponse> createFlashcard(
            @RequestBody FlashcardRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        validate(request);

        AppUser owner = findUser(jwt);
        Flashcard card = new Flashcard();
        copyFields(request, card);
        card.setOwner(owner);

        Flashcard saved = flashcardRepository.save(card);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(FlashcardResponse.from(saved));
    }

    @PutMapping("/flashcards/{id}")
    public ResponseEntity<FlashcardResponse> updateFlashcard(
            @PathVariable Long id,
            @RequestBody FlashcardRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        validate(request);

        Long userId = getUserId(jwt);
        Flashcard card = flashcardRepository.findByIdAndOwner_Id(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        copyFields(request, card);
        Flashcard saved = flashcardRepository.save(card);

        return ResponseEntity.ok(FlashcardResponse.from(saved));
    }

    @DeleteMapping("/flashcards/{id}")
    public ResponseEntity<Void> deleteFlashcard(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = getUserId(jwt);
        Flashcard card = flashcardRepository.findByIdAndOwner_Id(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        flashcardRepository.delete(card);
        return ResponseEntity.noContent().build();
    }

    private Long getUserId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    private AppUser findUser(Jwt jwt) {
        return userRepository.findById(getUserId(jwt))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private void validate(FlashcardRequest request) {
        if (request.subject() == null || request.subject().isBlank()
                || request.question() == null || request.question().isBlank()
                || request.answer() == null || request.answer().isBlank()
                || request.difficultyLevel() == null || request.difficultyLevel().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Alle Felder müssen ausgefüllt sein."
            );
        }
    }

    private void copyFields(FlashcardRequest request, Flashcard card) {
        card.setSubject(request.subject().trim());
        card.setQuestion(request.question().trim());
        card.setAnswer(request.answer().trim());
        card.setDifficultyLevel(request.difficultyLevel().trim());
    }
}