package fr.grelu.security.api_gateway.introspector;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.*;

public class ClaimResolver {

    private static final String SCOPE_FORMAT = "SCOPE_%s";
    private static final String ROLE_FORMAT = "ROLE_%s";

    public static Collection<? extends GrantedAuthority> resolveScopes(final Collection<String> scopes) {
        if (null == scopes) {
            return List.of();
        }
        return scopes.stream()
                .map(String::toUpperCase)
                .map(SCOPE_FORMAT::formatted)
                .map(SimpleGrantedAuthority::new)
                .toList();
    }

    public static Collection<? extends GrantedAuthority> resolveRoles(final String path, final Map<String, Object> contents) {
        final String[] fragments = path.split("\\.");
        final List<String> paths = new ArrayList<>(Arrays.asList(fragments));
        return resolve(ROLE_FORMAT, paths, contents);
    }

    private static Collection<? extends GrantedAuthority> resolve(final String prefix, final List<String> paths, final Map<String, Object> contents) {
        if (null == contents || paths.isEmpty()) {
            return List.of();
        }
        final Object value = contents.get(paths.removeFirst());
        return process(prefix, paths, value);
    }

    private static Collection<? extends GrantedAuthority> process(final String prefix, final List<String> paths, final Object value) {
        return switch (value) {
            case final Collection<?> collection -> processCollection(prefix, collection);
            case final Map<?, ?> map -> processMap(prefix, paths, map);
            case null, default -> List.of();
        };
    }

    @SuppressWarnings("unchecked")
    private static Collection<? extends GrantedAuthority> processMap(final String prefix, final List<String> paths, final Map<?, ?> map) {
        if (!map.keySet().stream().allMatch(key -> key instanceof String)) {
            return List.of();
        }
        return resolve(prefix, paths, (Map<String, Object>) map);
    }

    private static Collection<? extends GrantedAuthority> processCollection(final String prefix, final Collection<?> collection) {
        return collection.stream()
                .map(object -> object.toString().toUpperCase())
                .map(authority -> new SimpleGrantedAuthority(prefix.formatted(authority)))
                .toList();
    }

}
