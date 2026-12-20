package ru.dbocharov.course.cache;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class CourseCacheInvalidationListener {
    private final CourseCache courseCache;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void invalidate(CourseCacheInvalidation event) {
        courseCache.evictCard(event.courseId());
        courseCache.evictPages();
    }
}
