package com.uxplima.uxmessentials.rest.http;

public final class HttpStatus {

    public static final int SWITCHING_PROTOCOLS = 101;

    public static final int OK = 200;

    public static final int BAD_REQUEST = 400;

    public static final int UNAUTHORIZED = 401;

    public static final int FORBIDDEN = 403;

    public static final int NOT_FOUND = 404;

    public static final int METHOD_NOT_ALLOWED = 405;

    public static final int PAYLOAD_TOO_LARGE = 413;

    public static final int UPGRADE_REQUIRED = 426;

    public static final int TOO_MANY_REQUESTS = 429;

    public static final int INTERNAL_ERROR = 500;

    public static final int NOT_IMPLEMENTED = 501;

    public static final int GATEWAY_TIMEOUT = 504;

    public static final int SERVICE_UNAVAILABLE = 503;

    private HttpStatus() {}

    public static String reason(int status) {
        return switch (status) {
            case SWITCHING_PROTOCOLS -> "Switching Protocols";
            case OK -> "OK";
            case BAD_REQUEST -> "Bad Request";
            case UNAUTHORIZED -> "Unauthorized";
            case FORBIDDEN -> "Forbidden";
            case NOT_FOUND -> "Not Found";
            case METHOD_NOT_ALLOWED -> "Method Not Allowed";
            case PAYLOAD_TOO_LARGE -> "Payload Too Large";
            case UPGRADE_REQUIRED -> "Upgrade Required";
            case TOO_MANY_REQUESTS -> "Too Many Requests";
            case INTERNAL_ERROR -> "Internal Server Error";
            case NOT_IMPLEMENTED -> "Not Implemented";
            case GATEWAY_TIMEOUT -> "Gateway Timeout";
            case SERVICE_UNAVAILABLE -> "Service Unavailable";
            default -> "Status";
        };
    }
}
