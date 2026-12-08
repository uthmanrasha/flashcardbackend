package com.flashlearn.backend;

public record FlashcardRequest(
        String subject,
        String question,
        String answer,
        String difficultyLevel
) {
}