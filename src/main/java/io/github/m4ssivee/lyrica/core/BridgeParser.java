package io.github.m4ssivee.lyrica.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;

public final class BridgeParser {
    private BridgeParser() {
    }

    /** What a bridge line is. */
    public enum Kind {
        SESSIONS,
        TRACK,
        NONE,
        ERROR,
        OTHER
    }

    public static BridgeParser.Kind kind(String line) {
        if (line == null) {
            return BridgeParser.Kind.OTHER;
        }
        String trimmed = line.trim();
        if (trimmed.isEmpty() || trimmed.charAt(0) != '{') {
            return BridgeParser.Kind.OTHER;
        }
        try {
            JsonElement root = JsonParser.parseString(trimmed);
            if (!root.isJsonObject()) {
                return BridgeParser.Kind.OTHER;
            }
            JsonObject o = root.getAsJsonObject();
            if (o.has("sessions")) {
                return BridgeParser.Kind.SESSIONS;
            }
            String status = str(o, "status");
            if (status.isEmpty()) {
                return BridgeParser.Kind.OTHER;
            }
            if ("Error".equalsIgnoreCase(status)) {
                return BridgeParser.Kind.ERROR;
            }
            return "None".equalsIgnoreCase(status) ? BridgeParser.Kind.NONE : BridgeParser.Kind.TRACK;
        } catch (RuntimeException e) {
            return BridgeParser.Kind.OTHER;
        }
    }

    public static NowPlaying parse(String line) {
        if (line == null) {
            return null;
        }

        String trimmed = line.trim();
        if (!trimmed.isEmpty() && trimmed.charAt(0) == '{') {
            JsonObject o;
            try {
                JsonElement root = JsonParser.parseString(trimmed);
                if (!root.isJsonObject()) {
                    return null;
                }

                o = root.getAsJsonObject();
            } catch (RuntimeException e) {
                return null;
            }

            String status = str(o, "status");
            if (status.isEmpty() || "Error".equalsIgnoreCase(status)) {
                return null;
            } else {
                return "None".equalsIgnoreCase(status)
                    ? NowPlaying.NONE
                    : new NowPlaying(
                        status,
                        str(o, "title"),
                        str(o, "artist"),
                        str(o, "album"),
                        lng(o, "posMs"),
                        lng(o, "durMs"),
                        lng(o, "updatedMs"),
                        str(o, "app"),
                        str(o, "thumb"),
                        0L
                    );
            }
        } else {
            return null;
        }
    }

    public static List<PlayerSession> parseSessions(String line) {
        if (line == null) {
            return null;
        }

        String trimmed = line.trim();
        if (!trimmed.isEmpty() && trimmed.charAt(0) == '{' && trimmed.contains("\"sessions\"")) {
            try {
                JsonElement root = JsonParser.parseString(trimmed);
                if (!root.isJsonObject()) {
                    return null;
                }

                JsonElement arr = root.getAsJsonObject().get("sessions");
                if (arr != null && arr.isJsonArray()) {
                    List<PlayerSession> out = new ArrayList<>();

                    for (JsonElement e : (JsonArray)arr) {
                        if (e.isJsonObject()) {
                            JsonObject o = e.getAsJsonObject();
                            String app = str(o, "app");
                            if (!app.isEmpty()) {
                                out.add(new PlayerSession(app, str(o, "title"), str(o, "artist"), str(o, "status")));
                            }
                        }
                    }

                    return List.copyOf(out);
                } else {
                    return null;
                }
            } catch (RuntimeException e) {
                return null;
            }
        } else {
            return null;
        }
    }

    public static String describe(String line) {
        if (line != null && !line.isBlank() && line.trim().charAt(0) == '{') {
            try {
                JsonObject o = JsonParser.parseString(line.trim()).getAsJsonObject();
                String status = str(o, "status");
                String message = str(o, "message");
                String problems = str(o, "problems");
                String out = message.isEmpty() ? status : status + ": " + message;
                return problems.isEmpty() ? out : out + " (" + problems + ")";
            } catch (RuntimeException e) {
                return "unreadable output";
            }
        } else {
            return line == null ? "" : line.trim();
        }
    }

    private static String str(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : "";
    }

    private static long lng(JsonObject o, String key) {
        JsonElement e = o.get(key);
        if (e != null && !e.isJsonNull()) {
            try {
                return e.getAsLong();
            } catch (RuntimeException ex) {
                return 0L;
            }
        } else {
            return 0L;
        }
    }
}
