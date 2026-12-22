package util;

/** 요청 데이터에서 필요한 문자열 필드만 안전하게 읽는 최소 JSON 파서. */
public final class JsonFieldReader {
    private JsonFieldReader() {}

    /** 최상위 객체에서 key의 문자열 값을 찾는다. 중첩된 message 안의 동명 키는 무시한다. */
    public static String topLevelString(String json, String key) {
        if (json == null || key == null) return null;
        int length = json.length();
        int i = skipWhitespace(json, 0);
        if (i >= length || json.charAt(i++) != '{') return null;
        i = skipWhitespace(json, i);
        if (i < length && json.charAt(i) == '}') return null;

        while (i < length) {
            int[] cursor = {i};
            String field = readString(json, cursor);
            if (field == null) return null;
            i = skipWhitespace(json, cursor[0]);
            if (i >= length || json.charAt(i++) != ':') return null;
            i = skipWhitespace(json, i);

            if (i < length && json.charAt(i) == '"') {
                cursor[0] = i;
                String value = readString(json, cursor);
                if (value == null) return null;
                if (key.equals(field)) return value;
                i = skipWhitespace(json, cursor[0]);
            } else {
                i = skipValue(json, i, 0);
                if (i < 0) return null;
            }

            i = skipWhitespace(json, i);
            if (i < length && json.charAt(i) == ',') {
                i++;
                continue;
            }
            return null;
        }
        return null;
    }

    private static String readString(String json, int[] cursor) {
        int i = cursor[0];
        int length = json.length();
        if (i >= length || json.charAt(i) != '"') return null;
        i++;
        StringBuilder result = new StringBuilder();
        while (i < length) {
            char c = json.charAt(i++);
            if (c == '"') {
                cursor[0] = i;
                return result.toString();
            }
            if (c == '\\') {
                if (i >= length) return null;
                char escaped = json.charAt(i++);
                switch (escaped) {
                    case '"': result.append('"'); break;
                    case '\\': result.append('\\'); break;
                    case '/': result.append('/'); break;
                    case 'b': result.append('\b'); break;
                    case 'f': result.append('\f'); break;
                    case 'n': result.append('\n'); break;
                    case 'r': result.append('\r'); break;
                    case 't': result.append('\t'); break;
                    case 'u':
                        if (i + 4 > length) return null;
                        int code = 0;
                        for (int j = 0; j < 4; j++) {
                            int digit = Character.digit(json.charAt(i++), 16);
                            if (digit < 0) return null;
                            code = (code << 4) | digit;
                        }
                        result.append((char) code);
                        break;
                    default: return null;
                }
            } else {
                if (c < 0x20) return null;
                result.append(c);
            }
        }
        return null;
    }

    private static int skipValue(String json, int i, int depth) {
        if (depth > 20) return -1;
        i = skipWhitespace(json, i);
        if (i >= json.length()) return -1;
        char c = json.charAt(i);
        if (c == '"') {
            int[] cursor = {i};
            return readString(json, cursor) == null ? -1 : cursor[0];
        }
        if (c == '{') {
            i = skipWhitespace(json, i + 1);
            if (i < json.length() && json.charAt(i) == '}') return i + 1;
            while (i < json.length()) {
                int[] cursor = {i};
                if (readString(json, cursor) == null) return -1;
                i = skipWhitespace(json, cursor[0]);
                if (i >= json.length() || json.charAt(i++) != ':') return -1;
                i = skipValue(json, i, depth + 1);
                if (i < 0) return -1;
                i = skipWhitespace(json, i);
                if (i >= json.length()) return -1;
                char delimiter = json.charAt(i++);
                if (delimiter == '}') return i;
                if (delimiter != ',') return -1;
            }
            return -1;
        }
        if (c == '[') {
            i = skipWhitespace(json, i + 1);
            if (i < json.length() && json.charAt(i) == ']') return i + 1;
            while (i < json.length()) {
                i = skipValue(json, i, depth + 1);
                if (i < 0) return -1;
                i = skipWhitespace(json, i);
                if (i >= json.length()) return -1;
                char delimiter = json.charAt(i++);
                if (delimiter == ']') return i;
                if (delimiter != ',') return -1;
            }
            return -1;
        }
        int start = i;
        while (i < json.length() && ",}]".indexOf(json.charAt(i)) < 0) i++;
        if (i == start) return -1;
        String token = json.substring(start, i).trim();
        if (token.equals("true") || token.equals("false") || token.equals("null")) return i;
        try {
            Double.parseDouble(token);
            return i;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static int skipWhitespace(String json, int i) {
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c != ' ' && c != '\t' && c != '\r' && c != '\n') break;
            i++;
        }
        return i;
    }
}
