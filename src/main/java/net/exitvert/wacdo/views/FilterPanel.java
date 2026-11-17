package net.exitvert.wacdo.views;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.util.UriUtils;

/**
 * The state of a filter panel: the criteria currently applied, and the URLs that change them.
 *
 * <p>The panel is built by the controller from the request parameters and exposed to the
 * templates. It carries no business rule — it only knows how to build the links of the panel:
 * the link that drops one criterion, the link that drops them all, and the link that moves to
 * another page while keeping the current criteria.
 *
 * <p>Building these links in Java rather than in Thymeleaf is deliberate: a template cannot
 * express "every criterion except this one" as a query string.
 */
public class FilterPanel {

    private final String path;
    private final Map<String, String> criteria;

    /**
     * @param path     the path of the listing, without any query parameter
     * @param criteria the applied criteria, keyed by parameter name
     */
    public FilterPanel(String path, Map<String, String> criteria) {
        this.path = path;
        this.criteria = new LinkedHashMap<>(criteria);
    }

    /**
     * The value applied to the given criterion, {@code null} when it is not applied.
     *
     * @param name the name of the criterion
     * @return the value applied to the criterion, {@code null} when it is not applied
     */
    public String value(String name) {
        return criteria.get(name);
    }

    /**
     * Whether the given criterion currently filters the listing.
     *
     * @param name the name of the criterion
     * @return {@code true} when the criterion filters the listing
     */
    public boolean hasValue(String name) {
        String value = criteria.get(name);
        return value != null && !value.isBlank();
    }

    /**
     * Whether at least one criterion filters the listing.
     *
     * @return {@code true} when at least one criterion filters the listing
     */
    public boolean isActive() {
        return criteria.keySet().stream().anyMatch(this::hasValue);
    }

    /**
     * The URL of the listing without the given criterion, keeping the other ones.
     *
     * @param name the name of the criterion to drop
     * @return the URL of the listing without that criterion
     */
    public String urlWithout(String name) {
        return build(name, null);
    }

    /**
     * The URL of the listing without any criterion.
     *
     * @return the URL of the listing without any criterion
     */
    public String urlWithoutAll() {
        return path;
    }

    /**
     * The URL of the listing with the current criteria, on the given page.
     *
     * @param page the zero-based index of the requested page
     * @return the URL of the listing on that page
     */
    public String urlWithPage(int page) {
        return build(null, page);
    }

    /**
     * The URL of the listing, with the current criteria but one.
     *
     * @param excluded the name of the criterion to drop, {@code null} when none is dropped
     * @param page     the zero-based index of the requested page, {@code null} when the page is
     *                 left out
     * @return the URL of the listing
     */
    private String build(String excluded, Integer page) {
        StringBuilder url = new StringBuilder(path);
        boolean first = true;

        for (Map.Entry<String, String> criterion : criteria.entrySet()) {
            if (criterion.getKey().equals(excluded) || !hasValue(criterion.getKey())) {
                continue;
            }
            url.append(first ? "?" : "&").append(criterion.getKey()).append('=')
                    .append(UriUtils.encodeQueryParam(criterion.getValue(), StandardCharsets.UTF_8));
            first = false;
        }

        if (page != null && page > 0) {
            url.append(first ? "?" : "&").append("page=").append(page);
        }

        return url.toString();
    }
}
