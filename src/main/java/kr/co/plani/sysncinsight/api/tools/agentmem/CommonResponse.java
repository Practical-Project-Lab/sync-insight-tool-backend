package kr.co.plani.sysncinsight.api.tools.agentmem;

record CommonResponse<T>(boolean success, String code, String message, T data) {
    static <T> CommonResponse<T> success(T data) {
        return new CommonResponse<>(true, "200", "SUCCESS", data);
    }

    static CommonResponse<Void> failure(int status, String message) {
        return new CommonResponse<>(false, Integer.toString(status), message, null);
    }
}
