package org.example.b4.controller;

import lombok.RequiredArgsConstructor;
import org.example.b4.model.Candidate;
import org.example.b4.service.CandidateETLService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/candidates")
@RequiredArgsConstructor
public class CandidateController {
    private final CandidateETLService candidateETLService;
    @PostMapping
    public Candidate saveCandidate(@RequestBody String text){
        return candidateETLService.saveCandidate(text);
    }
}
