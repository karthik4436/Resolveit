
package com.helpdesk.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.helpdesk.exception.BadRequestException;

import java.util.Map;

@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController {

    private static final Logger log =
            LoggerFactory.getLogger(KnowledgeController.class);

    private final ChatClient chatClient;

    public KnowledgeController(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    @PostMapping
    public Map<String, String> ask(
            @RequestBody Map<String, String> body) {

        String question = body.get("question");

        if (question == null || question.isBlank()
                || question.length() > 2000) {

            throw new BadRequestException(
                    "Enter 1-2000 characters");
        }

        try {

            String answer = chatClient.prompt()
                    .system("""
                        You are ResolveIT, an AI-powered IT
                        helpdesk assistant.

                        Your responsibilities:
                        1. Identify common IT problems.
                        2. Provide clear step-by-step solutions.
                        3. Suggest safe troubleshooting methods.
                        4. Recommend raising a ticket if needed.
                        5. Never request passwords or sensitive data.
                        6. Only answer IT support-related questions.
                        7. Use simple and understandable language.
                        8. Do not invent technical information.
                        """)
                    .user(question.trim())
                    .call()
                    .content();

            if (answer == null || answer.isBlank()) {
                return Map.of("answer",
                        "No response received. Please try again.");
            }

            return Map.of("answer", answer);

        } catch (Exception e) {

            log.error("Gemini request failed: {}",
                    e.getClass().getSimpleName());

            if (e instanceof org.springframework.web.client.RestClientResponseException responseError) {
                log.error("Gemini HTTP status: {}",
                        responseError.getStatusCode());
            }

            return Map.of("answer",
                    "AI service unavailable. Please try again later.");
        }
    }
}
