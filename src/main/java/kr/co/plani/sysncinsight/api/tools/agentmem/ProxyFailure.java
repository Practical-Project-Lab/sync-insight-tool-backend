package kr.co.plani.sysncinsight.api.tools.agentmem;

import org.springframework.http.HttpStatusCode;

final class ProxyFailure extends RuntimeException {
    private final HttpStatusCode status;

    ProxyFailure(HttpStatusCode status, String message) {
        super(message);
        this.status = status;
    }

    HttpStatusCode status() {
        return status;
    }
}
