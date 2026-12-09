package com.wolaitou.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wolaitou.common.api.ApiResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Objects;

/**
 * 保护仅用于服务间通信的 /internal/** 接口。网关不会把该路径暴露给浏览器。
 */
public class InternalApiKeyFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Internal-Key";

    private final String expectedKey;
    private final ObjectMapper objectMapper;

    public InternalApiKeyFilter(String expectedKey, ObjectMapper objectMapper) {
        this.expectedKey = expectedKey;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String actualKey = request.getHeader(HEADER);
        if (expectedKey == null || expectedKey.isBlank() || !Objects.equals(expectedKey, actualKey)
                || !MessageDigest.isEqual(expectedKey.getBytes(StandardCharsets.UTF_8),
                actualKey == null ? new byte[0] : actualKey.getBytes(StandardCharsets.UTF_8))) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            objectMapper.writeValue(response.getWriter(), ApiResponse.error(401, "非法内部调用"));
            return;
        }
        filterChain.doFilter(request, response);
    }
}
