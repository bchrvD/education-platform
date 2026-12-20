package ru.dbocharov.course.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.dbocharov.course.controller.CourseController;
import ru.dbocharov.course.dto.ApiError;
import ru.dbocharov.course.web.TraceIdFilter;

import java.util.UUID;

@RestControllerAdvice(assignableTypes = {CourseController.class})
public class CourseExceptionHandler {
    private final static String NO_SUCH_COURSE_CODE = "NO_SUCH_COURSE";
    private final static String ACCESS_DENIED_CODE = "ACCESS_DENIED";
    private final static String NOT_VALID_REQUEST_EXCEPTION_CODE = "NOT_VALID_REQUEST_EXCEPTION";



    @ExceptionHandler(NoSuchCourseException.class)
    public ResponseEntity<ApiError> handleNoSuchCourseException(NoSuchCourseException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(
                NO_SUCH_COURSE_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDeniedException(AccessDeniedException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ApiError(
                ACCESS_DENIED_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

    @ExceptionHandler(NotValidRequestException.class)
    public ResponseEntity<ApiError> handleNotValidRequestException(NotValidRequestException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiError(
                NOT_VALID_REQUEST_EXCEPTION_CODE,
                ex.getMessage(),
                UUID.fromString((String) request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))
        ));
    }

}
