package fr.grelu.security.api_gateway.filter.servlet;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.util.*;

public class CustomHeaderHttpServletRequestWrapper extends HttpServletRequestWrapper {

    private final Map<String, Collection<String>> customHeaders;

    private CustomHeaderHttpServletRequestWrapper(final HttpServletRequest request, final Map<String, Collection<String>> headers) {
        super(request);
        this.customHeaders = headers;
    }

    public static HttpServletRequestWrapper from(final HttpServletRequest request, final String userIdentifier, final String jwt, final Collection<String> authorities) {
        final Map<String, Collection<String>> customHeaders = Map.of(
                "x-user-signature", Set.of(jwt),
                "x-user-id", Set.of(userIdentifier),
                "x-user-authorities", authorities
        );

        return new CustomHeaderHttpServletRequestWrapper(request, customHeaders);
    }

    @Override
    public String getHeader(final String name) {
        final Collection<String> values = this.customHeaders.getOrDefault(name.toLowerCase(), List.of());
        return values.stream()
                .findFirst()
                .orElseGet(() -> super.getHeader(name));
    }

    @Override
    public Enumeration<String> getHeaders(final String name) {
        final Collection<String> values = this.customHeaders.get(name.toLowerCase());
        if (values != null) {
            return Collections.enumeration(values);
        }
        return super.getHeaders(name);
    }

    @Override
    public Enumeration<String> getHeaderNames() {
        final Collection<String> names = Collections.list(super.getHeaderNames());
        names.addAll(this.customHeaders.keySet());
        return Collections.enumeration(names);
    }

}
