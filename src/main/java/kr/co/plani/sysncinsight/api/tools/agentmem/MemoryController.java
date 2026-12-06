package kr.co.plani.sysncinsight.api.tools.agentmem;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(MemoryController.BASE_PATH)
final class MemoryController {
    static final String BASE_PATH = "/api/tools/agentmem";
    private final CoreClient core;

    MemoryController(CoreClient core) {
        this.core = core;
    }

    @GetMapping({"/v1/episodes", "/v1/episodes/{id}", "/v1/sessions/{id}", "/v1/categories"})
    CommonResponse<JsonNode> get(HttpServletRequest request) {
        return core.forward(HttpMethod.GET, corePath(request), request.getQueryString(), null);
    }

    @PostMapping(path = {"/v1/search", "/v1/answer", "/v1/classify", "/v1/document_pack"},
            consumes = MediaType.APPLICATION_JSON_VALUE)
    CommonResponse<JsonNode> post(HttpServletRequest request, @RequestBody JsonNode body) {
        return core.forward(HttpMethod.POST, corePath(request), request.getQueryString(), body);
    }

    private static String corePath(HttpServletRequest request) {
        // The MVC mappings allowlist the paths; retaining raw encoding avoids decoding episode IDs twice.
        return request.getRequestURI().substring(request.getContextPath().length() + BASE_PATH.length());
    }
}
