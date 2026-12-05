package vn.iriaegis.web;

import java.util.Map;
import java.util.regex.Pattern;

public final class QueryParams {
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
    private static final Pattern CODE = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]*");

    private QueryParams() {}

    public static void requirePage(int limit, int offset) {
        if (limit < 1 || limit > 500 || offset < 0) {
            throw ApiError.invalid("Giới hạn phân trang không hợp lệ.");
        }
    }

    public static String orderBy(String sort, Map<String, String> allowed, String tieBreaker, String invalidMessage) {
        if (sort == null || sort.isBlank()) throw ApiError.invalid(invalidMessage);
        boolean descending = sort.startsWith("-");
        String key = descending ? sort.substring(1) : sort;
        String column = allowed.get(key);
        if (column == null) throw ApiError.invalid(invalidMessage);
        String primary = column + (descending ? " DESC" : " ASC");
        if (tieBreaker == null || tieBreaker.equals(column)) return " ORDER BY " + primary;
        return " ORDER BY " + primary + ", " + tieBreaker;
    }

    public static String optionalText(String value, int maxLength, String tooLongMessage) {
        if (value == null || value.isBlank()) return null;
        String normalized = value.strip();
        if (normalized.length() > maxLength) throw ApiError.invalid(tooLongMessage);
        return normalized;
    }

    public static String requireEmail(String value, String invalidMessage) {
        String normalized = optionalEmail(value, invalidMessage);
        if (normalized == null) throw ApiError.invalid(invalidMessage);
        return normalized;
    }

    public static String optionalEmail(String value, String invalidMessage) {
        if (value == null || value.isBlank()) return null;
        String normalized = value.strip();
        if (normalized.length() > 254 || !EMAIL.matcher(normalized).matches()) {
            throw ApiError.invalid(invalidMessage);
        }
        return normalized;
    }

    public static boolean isValidCode(String value) {
        return value != null && CODE.matcher(value).matches();
    }
}
