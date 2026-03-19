package de.ragnarok.ragnarok.client;

import de.ragnarok.shared.dto.GenerationRequest;
import de.ragnarok.shared.dto.GenerationResponse;

public interface LlmClient {

    GenerationResponse generate(GenerationRequest request);
}
