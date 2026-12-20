package com.lifelab.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.GlobalExceptionHandler;
import com.lifelab.config.RateLimitProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/** Throttles state-changing requests (POST/PUT/PATCH/DELETE) per client address: the specific rule for an exact path, otherwise a general ceiling. */
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitProperties props;
    private final RateLimiter limiter;
    private final ObjectMapper objectMapper;

    public RateLimitFilter(RateLimitProperties props, RateLimiter limiter, ObjectMapper objectMapper) {
        this.props = props;
        this.limiter = limiter;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String method = request.getMethod();
        boolean readOnly = "GET".equals(method) || "HEAD".equals(method) || "OPTIONS".equals(method);
        return !props.enabled() || readOnly;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        String key = "default-writes";
        int limit = props.defaultWrites().limit();
        java.time.Duration window = props.defaultWrites().window();
        for (RateLimitProperties.Rule rule : props.rules()) {
            if (rule.path().equals(path)) {
                key = rule.path();
                limit = rule.limit();
                window = rule.window();
                break;
            }
        }
        // getRemoteAddr() is the real client only if the container is configured to trust the
        // forwarding proxy (server.forward-headers-strategy=native in production).
        RateLimiter.Decision d = limiter.tryAcquire(key + "|" + request.getRemoteAddr(), limit, window);
        if (!d.allowed()) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(d.retryAfterSeconds()));
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            objectMapper.writeValue(response.getOutputStream(), GlobalExceptionHandler.problem(
                    HttpStatus.TOO_MANY_REQUESTS, ErrorCode.TOO_MANY_REQUESTS,
                    "Too many requests, please try again later"));
            return;
        }
        chain.doFilter(request, response);
    }
}
