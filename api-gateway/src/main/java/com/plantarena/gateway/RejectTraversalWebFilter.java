package com.plantarena.gateway;

import java.util.Arrays;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/** Prevents downstream servers from normalizing a Swagger path into an internal path. */
@Component
public class RejectTraversalWebFilter implements WebFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        boolean traversal = exchange.getRequest().getPath().elements().stream()
            .filter(PathContainer.PathSegment.class::isInstance)
            .map(PathContainer.PathSegment.class::cast)
            .flatMap(segment -> Arrays.stream(segment.valueToMatch().replace('\\', '/').split("/")))
            .map(segment -> segment.split(";", 2)[0])
            .anyMatch(segment -> segment.equals(".") || segment.equals(".."));
        if (traversal) {
            exchange.getResponse().setStatusCode(HttpStatus.NOT_FOUND);
            return exchange.getResponse().setComplete();
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
