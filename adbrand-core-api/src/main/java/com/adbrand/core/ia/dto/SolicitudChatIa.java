package com.adbrand.core.ia.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

// Lo que se envía al servidor de IA (formato compatible con OpenAI).
// reasoning_effort: cuánto "piensa" el modelo antes de responder (Gemini, etc.). Si es null no se envía.
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SolicitudChatIa(
        String model,
        List<MensajeIa> messages,
        boolean stream,
        @JsonProperty("reasoning_effort") String reasoningEffort) {

    public SolicitudChatIa(String model, List<MensajeIa> messages, boolean stream) {
        this(model, messages, stream, null);
    }
}
