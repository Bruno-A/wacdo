package net.exitvert.wacdo.configurations;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * The cache of the application.
 *
 * <p>The caching is enabled here and not on the application class: the slices of the tests
 * ({@code @WebMvcTest}) do not load this class, and they have no reason to hold a cache.
 *
 * <p>The advice of the cache is given the order {@code 0}, so that it wraps the advice of the
 * transaction: the cache is filled and emptied <em>after</em> the commit of the transaction.
 * Without it, a read happening between the eviction and the commit would fill the cache with a
 * state the database does not hold yet, and that stale value would stay there.
 */
@Configuration
@EnableCaching(order = 0)
public class CacheConfiguration {

}
