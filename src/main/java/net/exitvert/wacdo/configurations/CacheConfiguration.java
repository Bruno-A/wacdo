package net.exitvert.wacdo.configurations;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * The cache of the application.
 */
@Configuration
@EnableCaching(order = 0)
public class CacheConfiguration {

}
