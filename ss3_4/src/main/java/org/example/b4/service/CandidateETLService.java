package org.example.b4.service;

import jakarta.transaction.Transactional;
import org.example.b4.model.Candidate;
import org.example.b4.model.CandidateExtraction;
import org.example.b4.repository.CandidateRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

@Service
public class CandidateETLService {

    private final ChatClient chatClient;
    private final CandidateRepository candidateRepository;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile(
                    "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$"
            );

    public CandidateETLService(
            ChatClient chatClient,
            CandidateRepository candidateRepository
    ) {
        this.chatClient = chatClient;
        this.candidateRepository = candidateRepository;
    }
    @Transactional
    public Candidate saveCandidate(String text){
        CandidateExtraction extraction=chatClient.prompt().system("""
                                Bạn là hệ thống trích xuất thông tin ứng viên.
                                Hãy đọc CV và trả về thông tin ứng viên.
                                
                                Các trường cần trích xuất:
                                - fullName
                                - phone
                                - email
                                - skills
                                - yearsExperience
                                """)
                .user(text)
                .call()
                .entity(CandidateExtraction.class);
        validate(extraction);
        Candidate candidate=new Candidate();
        candidate.setFullName(extraction.fullName());
        candidate.setPhone(extraction.phone());
        candidate.setEmail(extraction.email());
        candidate.setSkills(extraction.skills());
        candidate.setYearsExperience(extraction.yearsExperience());
        return candidateRepository.save(candidate);
    }
    void validate(CandidateExtraction extraction){
        if (extraction.fullName() == null
                || extraction.fullName().isBlank()) {

            throw new IllegalArgumentException(
                    "Họ tên ứng viên không được để trống"
            );
        }


        if (extraction.email() == null
                || !EMAIL_PATTERN.matcher(extraction.email()).matches()) {

            throw new IllegalArgumentException(
                    "Email ứng viên không hợp lệ"
            );
        }


        if (extraction.yearsExperience() == null
                || extraction.yearsExperience() < 0) {

            throw new IllegalArgumentException(
                    "Số năm kinh nghiệm phải >= 0"
            );
        }

        if (extraction.skills() == null) {
            throw new IllegalArgumentException(
                    "Danh sách kỹ năng không được null"
            );
        }
    }

}
