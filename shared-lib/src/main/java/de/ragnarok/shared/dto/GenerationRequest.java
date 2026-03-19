package de.ragnarok.shared.dto;

import java.util.List;

public record GenerationRequest(String prompt, List<String> context) {}
