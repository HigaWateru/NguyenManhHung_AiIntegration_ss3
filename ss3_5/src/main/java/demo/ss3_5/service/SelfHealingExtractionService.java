package demo.ss3_5.service;

import demo.ss3_5.model.CandidateExtraction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SelfHealingExtractionService {

    private static final Logger log = LoggerFactory.getLogger(SelfHealingExtractionService.class);

    private final ChatModel chatModel;
    private final BeanOutputConverter<CandidateExtraction> converter;

    public SelfHealingExtractionService(ChatModel chatModel) {
        this.chatModel = chatModel;
        this.converter = new BeanOutputConverter<>(CandidateExtraction.class);
    }

    public CandidateExtraction extractWithRetry(String rawText, int maxRetries) {
        int maxAttempts = 1 + Math.max(0, maxRetries);
        String formatInstructions = converter.getFormat();

        String initialPrompt = """
                Bạn là một trợ lý AI chuyên nghiệp có nhiệm vụ trích xuất thông tin từ CV (Hồ sơ xin việc).
                Hãy trích xuất các thông tin sau từ văn bản CV được cung cấp:
                - Họ và tên (fullName)
                - Số điện thoại (phone)
                - Email (email)
                - Danh sách kỹ năng (skills)
                - Số năm kinh nghiệm (yearsExperience)
                
                Yêu cầu nghiêm ngặt:
                1. Chỉ sử dụng thông tin có sẵn trong CV. Tuyệt đối không tự ý bịa đặt (hallucinate) thông tin.
                2. Trả về kết quả tuân thủ chính xác định dạng JSON được yêu cầu dưới đây.
                3. Không bao gồm bất kỳ văn bản giải thích nào khác ngoài định dạng JSON được yêu cầu. Không bọc JSON trong các ký tự markdown như ```json hoặc ```.
                
                Định dạng đầu ra yêu cầu:
                %s
                
                Nội dung CV cần trích xuất:
                ===
                %s
                ===
                """.formatted(formatInstructions, rawText);

        String currentPrompt = initialPrompt;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                String response = chatModel.call(currentPrompt);

                return converter.convert(response);
            } catch (Exception e) {
                String errorMessage = e.getMessage();
                log.warn("Attempt {} failed: {}", attempt, errorMessage);

                if (attempt == maxAttempts) {
                    break;
                }

                currentPrompt = initialPrompt + "\n\n" + """
                        Previous AI response failed to parse.

                        Jackson error:
                        %s

                        Please correct the previous response and return valid output according to the required format.
                        """.formatted(errorMessage);
            }
        }

        log.info("Fallback returned");
        return getFallbackCandidate();
    }

    private CandidateExtraction getFallbackCandidate() {
        return new CandidateExtraction(
                "Unknown",
                null,
                null,
                List.of(),
                0
        );
    }
}
