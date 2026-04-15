package com.qingka.minimal.config;

import com.qingka.minimal.common.Resp;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@RestControllerAdvice
public class RespStatusAdvice implements ResponseBodyAdvice<Object> {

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
    if (!(body instanceof Resp<?> resp) || !(response instanceof ServletServerHttpResponse servletResponse)) {
      return body;
    }

    int code = resp.getCode();
    if (code == HttpStatus.UNAUTHORIZED.value() || code == HttpStatus.FORBIDDEN.value() || code == HttpStatus.TOO_MANY_REQUESTS.value()) {
      servletResponse.getServletResponse().setStatus(code);
    }
    return body;
  }
}
