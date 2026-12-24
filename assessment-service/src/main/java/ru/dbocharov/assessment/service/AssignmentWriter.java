package ru.dbocharov.assessment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.assessment.entity.Assignment;
import ru.dbocharov.assessment.repository.AssignmentRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssignmentWriter {
    private final AssignmentRepository assignmentRepository;

    @Transactional
    public Assignment save(Assignment assignment) {
        return assignmentRepository.save(assignment);
    }
}
