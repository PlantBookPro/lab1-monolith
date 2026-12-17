package com.plantarena.tournaments.infrastructure.security;

import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

@Component
public class ActorContextWebFilter implements WebFilter, Ordered {

    static final String AUTHORIZATION_CONTEXT_KEY = "plantarena.authorization";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String authorization = exchange.getRequest().getHeaders().getFirst("Authorization");
        Context context = Context.empty();
        if (authorization != null) {
            context = context.put(AUTHORIZATION_CONTEXT_KEY, authorization);
        }
        return chain.filter(exchange).contextWrite(context);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
