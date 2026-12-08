package com.flashlearn.backend;

public record FlashcardResponse(
        Long id,
        String subject,
        String question,
        String answer,
        String difficultyLevel
) {
    public static FlashcardResponse from(Flashcard card) {
        return new FlashcardResponse(
                card.getId(),
                card.getSubject(),
                card.getQuestion(),
                card.getAnswer(),
                card.getDifficultyLevel()
        );
    }
}
