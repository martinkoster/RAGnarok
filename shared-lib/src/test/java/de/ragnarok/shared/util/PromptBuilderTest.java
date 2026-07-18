package de.ragnarok.shared.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PromptBuilderTest {

    @Test
    void shouldBuildPromptWithContext() {
        // Arrange
        final String question = "What is RAG?";
        final List<String> context = List.of("RAG stands for Retrieval-Augmented Generation", "It combines retrieval and generation");

        // Act
        final String prompt = PromptBuilder.buildRagPrompt(question, context);

        // Assert
        assertThat(prompt).startsWith("Context:");
        assertThat(prompt).contains("RAG stands for Retrieval-Augmented Generation");
        assertThat(prompt).contains("---");
        assertThat(prompt).contains("Question: What is RAG?");
        assertThat(prompt).endsWith("Answer:");
    }

    @Test
    void shouldBuildPromptWithoutContextWhenListIsEmpty() {
        // Arrange
        final String question = "What is RAG?";

        // Act
        final String prompt = PromptBuilder.buildRagPrompt(question, List.of());

        // Assert
        assertThat(prompt).isEqualTo("Question: What is RAG?\n\nAnswer:");
        assertThat(prompt).doesNotContain("Context:");
    }

    @Test
    void shouldBuildPromptWithoutContextWhenListIsNull() {
        // Arrange
        final String question = "What is RAG?";

        // Act
        final String prompt = PromptBuilder.buildRagPrompt(question, null);

        // Assert
        assertThat(prompt).isEqualTo("Question: What is RAG?\n\nAnswer:");
    }

    @Test
    void shouldThrowExceptionForNullQuestion() {
        // Arrange
        final List<String> context = List.of("some context");

        // Act & Assert
        assertThatThrownBy(() -> PromptBuilder.buildRagPrompt(null, context))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Question must not be null");
    }
}
