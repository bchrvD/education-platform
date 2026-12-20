package ru.dbocharov.course.cache;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import ru.dbocharov.course.dto.CoursePageResponse;
import ru.dbocharov.course.dto.CourseResponse;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class CourseCache {
    private final StringRedisTemplate redisTemplate;
    private final JsonMapper jsonMapper;

    private static final String COURSE_CARD_KEY_PREFIX = "course:card:v1:";
    private static final String COURSE_PAGE_KEY_PREFIX = "course:list:v1:";

    public Optional<CourseResponse> getCard(UUID id) {
        try {
            String key = COURSE_CARD_KEY_PREFIX + id.toString();
            String maybeHit = redisTemplate.opsForValue().get(key);
            if (maybeHit == null || maybeHit.isBlank()) return Optional.empty();
            CourseResponse course = jsonMapper.readValue(maybeHit, CourseResponse.class);
            if (course == null
                    || !id.equals(course.getId())
                    || course.getStatus() != CourseResponse.StatusEnum.PUBLISHED) {
                return Optional.empty();
            }
            return Optional.of(course);
        } catch (DataAccessException | JacksonException e) {
            log.warn("Не удалось прочитать кеш курса {}", id, e);
            return Optional.empty();
        }
    }

    public void putCard(CourseResponse course) {
        try {
            if (!CourseResponse.StatusEnum.PUBLISHED.equals(course.getStatus())) return;
            String key = COURSE_CARD_KEY_PREFIX + course.getId().toString();
            String json = jsonMapper.writeValueAsString(course);
            redisTemplate.opsForValue().set(
                    key, json, Duration.ofSeconds(60)
            );
        } catch (DataAccessException | JacksonException e) {
            log.warn("Не удалось закешировать курс {}", course.getId(), e);
        }
    }

    public void evictCard(UUID id) {
        try {
            String key = COURSE_CARD_KEY_PREFIX + id.toString();
            redisTemplate.delete(key);
        } catch (DataAccessException e) {
            log.warn("Не удалось удалить из кеша курс {}", id, e);
        }
    }

    public Optional<CoursePageResponse> getPage(int page, int size) {
        try {
            String key = COURSE_PAGE_KEY_PREFIX + page + ":" + size;
            String maybeHit = redisTemplate.opsForValue().get(key);
            if (maybeHit == null || maybeHit.isBlank()) return Optional.empty();

            CoursePageResponse coursePageResponse = jsonMapper.readValue(maybeHit, CoursePageResponse.class);
            if (coursePageResponse == null) {
                return Optional.empty();
            }
            if (!isCorrectCoursePageResponse(coursePageResponse)) return Optional.empty();
            if (!Objects.equals(coursePageResponse.getPage(), page)
                    || !Objects.equals(coursePageResponse.getSize(), size)) {
                return Optional.empty();
            }
            return Optional.of(coursePageResponse);
        } catch (DataAccessException | JacksonException e) {
            log.warn("Не удалось прочитать кеш страницы с курсами page: {} size: {}", page, size, e);
            return Optional.empty();
        }
    }

    public void putPage(CoursePageResponse response) {
        try {
            String key = COURSE_PAGE_KEY_PREFIX + response.getPage() + ":" + response.getSize();
            if (!isCorrectCoursePageResponse(response)) return;
            String json = jsonMapper.writeValueAsString(response);
            redisTemplate.opsForValue().set(
                    key,
                    json,
                    Duration.ofSeconds(60)
            );
        } catch (DataAccessException | JacksonException e) {
            log.warn("Не удалось закешировать страницу курсов page: {} size: {}", response.getPage(), response.getSize(), e);
        }
    }

    public void evictPages() {
        ScanOptions options = ScanOptions.scanOptions()
                .match(COURSE_PAGE_KEY_PREFIX + "*")
                .count(100)
                .build();

        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            List<String> batch = new ArrayList<>(100);

            while (cursor.hasNext()) {
                batch.add(cursor.next());

                if (batch.size() == 100) {
                    redisTemplate.delete(batch);
                    batch.clear();
                }
            }

            if (!batch.isEmpty()) {
                redisTemplate.delete(batch);
            }
        } catch (DataAccessException e) {
            log.warn("Не удалось удалить кеш страниц каталога", e);
        }
    }

    private boolean isCorrectCoursePageResponse(CoursePageResponse response) {
        return response.getItems() != null &&
                response.getItems().stream().allMatch(
                        item -> item != null && CourseResponse.StatusEnum.PUBLISHED.equals(item.getStatus()));
    }
}
