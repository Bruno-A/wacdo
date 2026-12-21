package net.exitvert.wacdo.services;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.interceptor.SimpleKey;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.models.JobPosition;
import net.exitvert.wacdo.repositories.JobPositionRepository;

@SpringBootTest
@Transactional
class JobPositionCacheTests {

    private static final String CACHE_NAME = "jobPositionTitles";

    @Autowired
    private JobPositionService jobPositionService;

    @Autowired
    private JobPositionRepository jobPositionRepository;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void clearTheCachesBeforeTheTest() {
        clearTheCaches();
    }

    @AfterEach
    void clearTheCachesAfterTheTest() {
        clearTheCaches();
    }

    @Test
    void servesTheTitlesFromTheCache() {
        List<String> first = jobPositionService.findAllTitles();

        List<String> second = jobPositionService.findAllTitles();

        assertThat(second).isSameAs(first);
    }

    @Test
    void doesNotReadTheDatabaseAgainWhileTheTitlesAreCached() {
        jobPositionService.findAllTitles();

        renameBehindTheBackOfTheService("Responsable de Quart", "Responsable de Salle");

        assertThat(jobPositionRepository.findAll())
                .extracting(JobPosition::getTitle)
                .contains("Responsable de Salle");
        assertThat(jobPositionService.findAllTitles())
                .contains("Responsable de Quart")
                .doesNotContain("Responsable de Salle");
    }

    @Test
    void emptiesTheCacheWhenAJobPositionIsCreated() {
        jobPositionService.findAllTitles();

        jobPositionService.create("Équipier de nuit");

        assertThat(theCachedTitles()).isNull();
        assertThat(jobPositionService.findAllTitles()).contains("Équipier de nuit");
    }

    @Test
    void emptiesTheCacheWhenAJobPositionIsRenamed() {
        jobPositionService.findAllTitles();

        jobPositionService.update(idOf("Responsable de Quart"), "Responsable de Salle");

        assertThat(theCachedTitles()).isNull();
        assertThat(jobPositionService.findAllTitles())
                .contains("Responsable de Salle")
                .doesNotContain("Responsable de Quart");
    }

    private Object theCachedTitles() {
        Cache.ValueWrapper cached = cacheManager.getCache(CACHE_NAME).get(SimpleKey.EMPTY);

        return cached == null ? null : cached.get();
    }

    private void renameBehindTheBackOfTheService(String title, String newTitle) {
        JobPosition jobPosition = jobPositionRepository.findAll().stream()
                .filter(candidate -> candidate.getTitle().equals(title))
                .findFirst()
                .orElseThrow();

        jobPosition.setTitle(newTitle);
        jobPositionRepository.flush();
    }

    private Long idOf(String title) {
        return jobPositionRepository.findAll().stream()
                .filter(candidate -> candidate.getTitle().equals(title))
                .map(JobPosition::getId)
                .findFirst()
                .orElseThrow();
    }

    private void clearTheCaches() {
        cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
    }
}
