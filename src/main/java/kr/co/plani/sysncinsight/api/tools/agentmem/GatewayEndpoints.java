package kr.co.plani.sysncinsight.api.tools.agentmem;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestController
final class GatewayEndpoints {
    @GetMapping("/health")
    Map<String, String> health() {
        return Map.of("status", "UP");
    }
}

@RestControllerAdvice
final class GatewayErrors {
    @ExceptionHandler(ProxyFailure.class)
    ResponseEntity<CommonResponse<Void>> coreFailure(ProxyFailure failure) {
        return ResponseEntity.status(failure.status())
                .body(CommonResponse.failure(failure.status().value(), failure.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<CommonResponse<Void>> malformedBody() {
        return ResponseEntity.badRequest().body(CommonResponse.failure(400, "Invalid JSON body"));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<CommonResponse<Void>> invalidMediaType() {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(CommonResponse.failure(415, "Content-Type must be application/json"));
    }
}
