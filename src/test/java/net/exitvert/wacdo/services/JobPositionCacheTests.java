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

/**
 * The cache of the titles of the job positions.
 *
 * <p>The titles are read by the three screens that filter on a function, and they only change
 * when a job position is created or renamed. The cache holds them between those two writes, and
 * the writes empty it.
 *
 * <p>The cache does not follow the rollback of the transaction of the test: it is emptied before
 * and after every test, so that a test never reads a title the database does not hold.
 */
@SpringBootTest
@Transactional
class JobPositionCacheTests {

    /** The name of the cache holding the titles of the job positions. */
    private static final String CACHE_NAME = "jobPositionTitles";

    @Autowired
    private JobPositionService jobPositionService;

    @Autowired
    private JobPositionRepository jobPositionRepository;

    @Autowired
    private CacheManager cacheManager;

    /**
     * The cache is emptied before the test, so that it starts empty.
     */
    @BeforeEach
    void clearTheCachesBeforeTheTest() {
        clearTheCaches();
    }

    /**
     * The cache is emptied after the test, so that the next test does not read the titles of a
     * database the transaction of this test has rolled back.
     */
    @AfterEach
    void clearTheCachesAfterTheTest() {
        clearTheCaches();
    }

    /**
     * The second call is served by the cache: it hands back the very same list.
     */
    @Test
    void servesTheTitlesFromTheCache() {
        List<String> first = jobPositionService.findAllTitles();

        List<String> second = jobPositionService.findAllTitles();

        assertThat(second).isSameAs(first);
    }

    /**
     * The cache answers with the titles it holds, and the database is not read again: the job
     * position is renamed behind the back of the service, which does not empty the cache, and
     * the list still carries the former title.
     */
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

    /**
     * A new job position is a new title: the cache is emptied, and the list carries it.
     */
    @Test
    void emptiesTheCacheWhenAJobPositionIsCreated() {
        jobPositionService.findAllTitles();

        jobPositionService.create("Équipier de nuit");

        assertThat(theCachedTitles()).isNull();
        assertThat(jobPositionService.findAllTitles()).contains("Équipier de nuit");
    }

    /**
     * A renamed job position is a new title too: the cache is emptied, and the list carries the
     * new one instead of the former one.
     */
    @Test
    void emptiesTheCacheWhenAJobPositionIsRenamed() {
        jobPositionService.findAllTitles();

        jobPositionService.update(idOf("Responsable de Quart"), "Responsable de Salle");

        assertThat(theCachedTitles()).isNull();
        assertThat(jobPositionService.findAllTitles())
                .contains("Responsable de Salle")
                .doesNotContain("Responsable de Quart");
    }

    /**
     * The titles held by the cache, or {@code null} when the cache is empty.
     *
     * @return the cached titles
     */
    private Object theCachedTitles() {
        Cache.ValueWrapper cached = cacheManager.getCache(CACHE_NAME).get(SimpleKey.EMPTY);

        return cached == null ? null : cached.get();
    }

    /**
     * Renames a job position without going through the service, so that the cache is not told
     * of the change.
     *
     * @param title   the title of the job position to rename
     * @param newTitle the new title of the job position
     */
    private void renameBehindTheBackOfTheService(String title, String newTitle) {
        JobPosition jobPosition = jobPositionRepository.findAll().stream()
                .filter(candidate -> candidate.getTitle().equals(title))
                .findFirst()
                .orElseThrow();

        jobPosition.setTitle(newTitle);
        jobPositionRepository.flush();
    }

    /**
     * The identifier of the job position carrying the given title.
     *
     * @param title the title of the job position
     * @return the identifier of the job position
     */
    private Long idOf(String title) {
        return jobPositionRepository.findAll().stream()
                .filter(candidate -> candidate.getTitle().equals(title))
                .map(JobPosition::getId)
                .findFirst()
                .orElseThrow();
    }

    /**
     * Empties every cache of the application.
     */
    private void clearTheCaches() {
        cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
    }
}
