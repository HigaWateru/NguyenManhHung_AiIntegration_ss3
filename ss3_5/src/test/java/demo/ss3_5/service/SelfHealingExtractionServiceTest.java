package demo.ss3_5.service;

import demo.ss3_5.model.CandidateExtraction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.model.ChatModel;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SelfHealingExtractionServiceTest {

    @Mock
    private ChatModel chatModel;

    private SelfHealingExtractionService service;

    @BeforeEach
    void setUp() {
        service = new SelfHealingExtractionService(chatModel);
    }

    @Test
    void testExtractWithRetry_SuccessFirstTime() {
        // Arrange
        String validJson = """
                {
                  "fullName": "Nguyen Van A",
                  "phone": "0987654321",
                  "email": "a@example.com",
                  "skills": ["Java", "Spring Boot", "SQL"],
                  "yearsExperience": 5
                }
                """;
        when(chatModel.call(anyString())).thenReturn(validJson);

        CandidateExtraction result = service.extractWithRetry("Raw CV text here", 3);

        assertNotNull(result);
        assertEquals("Nguyen Van A", result.fullName());
        assertEquals("0987654321", result.phone());
        assertEquals("a@example.com", result.email());
        assertEquals(List.of("Java", "Spring Boot", "SQL"), result.skills());
        assertEquals(5, result.yearsExperience());

        verify(chatModel, times(1)).call(anyString());
    }

    @Test
    void testExtractWithRetry_SuccessOnRetry() {
        // Arrange
        String invalidJson = "Invalid JSON response";
        String validJson = """
                {
                  "fullName": "Nguyen Van B",
                  "phone": "0123456789",
                  "email": "b@example.com",
                  "skills": ["Python", "Docker"],
                  "yearsExperience": 3
                }
                """;

        when(chatModel.call(anyString()))
                .thenReturn(invalidJson)
                .thenReturn(validJson);

        CandidateExtraction result = service.extractWithRetry("Raw CV text here", 2);

        assertNotNull(result);
        assertEquals("Nguyen Van B", result.fullName());
        assertEquals("0123456789", result.phone());
        assertEquals("b@example.com", result.email());
        assertEquals(List.of("Python", "Docker"), result.skills());
        assertEquals(3, result.yearsExperience());

        verify(chatModel, times(2)).call(anyString());

        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(chatModel, times(2)).call(promptCaptor.capture());
        List<String> capturedPrompts = promptCaptor.getAllValues();

        String retryPrompt = capturedPrompts.get(1);
        assertTrue(retryPrompt.contains("Previous AI response failed to parse."));
        assertTrue(retryPrompt.contains("Jackson error:"));
    }

    @Test
    void testExtractWithRetry_AllRetriesFail_ReturnsFallback() {
        when(chatModel.call(anyString())).thenReturn("Invalid JSON response");

        CandidateExtraction result = service.extractWithRetry("Raw CV text here", 2);

        assertNotNull(result);
        assertEquals("Unknown", result.fullName());
        assertNull(result.phone());
        assertNull(result.email());
        assertTrue(result.skills().isEmpty());
        assertEquals(0, result.yearsExperience());

        verify(chatModel, times(3)).call(anyString());
    }

    @Test
    void testExtractWithRetry_MaxRetriesZero_NoRetries() {
        when(chatModel.call(anyString())).thenReturn("Invalid JSON response");

        CandidateExtraction result = service.extractWithRetry("Raw CV text here", 0);

        assertNotNull(result);
        assertEquals("Unknown", result.fullName());
        verify(chatModel, times(1)).call(anyString());
    }
}
