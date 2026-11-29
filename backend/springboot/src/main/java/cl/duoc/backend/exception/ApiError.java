package cl.duoc.backend.exception;
public class ApiError extends RuntimeException {
    public final int status;
    public ApiError(int status, String message) { super(message); this.status=status; }
    public static ApiError bad(String message) { return new ApiError(400,message); }
    public static ApiError missing(String message) { return new ApiError(404,message); }
    public static ApiError forbidden(String message) { return new ApiError(403,message); }
    public static ApiError conflict(String message) { return new ApiError(409,message); }
}
