package ru.dbocharov.assessment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.assessment.entity.Assignment;
import ru.dbocharov.assessment.entity.AssignmentStatus;
import ru.dbocharov.assessment.repository.AssignmentRepository;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssignmentActions {
    private final AssignmentRepository assignmentRepository;

    @Transactional
    public Assignment save(Assignment assignment) {
        return assignmentRepository.save(assignment);
    }

    public Page<Assignment> getPublishAssignmentsByCourse(UUID courseId, Pageable pageable) {
        return assignmentRepository.findAssignmentsByCourseIdAndStatus(courseId, AssignmentStatus.PUBLISHED, pageable);
    }

    public Page<Assignment> getPublishAndDraftAssignmentsByCourse(UUID courseId, Pageable pageable) {
        return assignmentRepository.findAssignmentsByCourseId(courseId, pageable);
    }
}
