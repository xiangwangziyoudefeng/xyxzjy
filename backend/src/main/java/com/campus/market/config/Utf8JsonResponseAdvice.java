package com.campus.market.config;

import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import java.nio.charset.StandardCharsets;

/**
 * Declares UTF-8 explicitly for JSON without adding a meaningless charset to binary resources.
 */
@RestControllerAdvice
public class Utf8JsonResponseAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(
            Object body,
            MethodParameter returnType,
            MediaType selectedContentType,
            Class<? extends HttpMessageConverter<?>> selectedConverterType,
            ServerHttpRequest request,
            ServerHttpResponse response
    ) {
        if (MediaType.APPLICATION_JSON.isCompatibleWith(selectedContentType)
                || selectedContentType.getSubtype().endsWith("+json")) {
            response.getHeaders().setContentType(new MediaType(
                    selectedContentType.getType(), selectedContentType.getSubtype(), StandardCharsets.UTF_8));
        }
        return body;
    }
}
