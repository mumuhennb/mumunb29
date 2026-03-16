package com.qingka.minimal.config;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;

@RestControllerAdvice
public class ClientDisconnectAdvice {
  private static final Logger log = LoggerFactory.getLogger(ClientDisconnectAdvice.class);

  @ExceptionHandler(AsyncRequestNotUsableException.class)
  public void handleAsyncRequestNotUsable(AsyncRequestNotUsableException ex, HttpServletRequest request) {
    // The client closed the connection before the response finished writing.
    // This is expected during refresh/navigation and should not be logged as warning noise.
    if (log.isDebugEnabled()) {
      log.debug("Client disconnected: {} {}", request.getMethod(), request.getRequestURI());
    }
  }
}
