package itc.healthtrackapp.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

final class FirestoreMapper {
    private FirestoreMapper() {
    }

    static JsonObject document(Map<String, Object> values) {
        JsonObject root = new JsonObject();
        JsonObject fields = new JsonObject();
        values.forEach((key, value) -> {
            if (value != null) {
                fields.add(key, value(value));
            }
        });
        root.add("fields", fields);
        return root;
    }

    static Map<String, Object> fields(JsonObject document) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (document == null || !document.has("fields")) {
            return map;
        }
        JsonObject fields = document.getAsJsonObject("fields");
        for (String key : fields.keySet()) {
            map.put(key, readValue(fields.getAsJsonObject(key)));
        }
        return map;
    }

    static String documentId(JsonObject document) {
        if (document == null || !document.has("name")) {
            return "";
        }
        String name = document.get("name").getAsString();
        int lastSlash = name.lastIndexOf('/');
        return lastSlash >= 0 ? name.substring(lastSlash + 1) : name;
    }

    private static JsonObject value(Object value) {
        JsonObject json = new JsonObject();
        if (value instanceof String s) {
            json.addProperty("stringValue", s);
        } else if (value instanceof Integer i) {
            json.addProperty("integerValue", i);
        } else if (value instanceof Long l) {
            json.addProperty("integerValue", l);
        } else if (value instanceof Double d) {
            json.addProperty("doubleValue", d);
        } else if (value instanceof Float f) {
            json.addProperty("doubleValue", f);
        } else if (value instanceof Boolean b) {
            json.addProperty("booleanValue", b);
        } else if (value instanceof Instant instant) {
            json.addProperty("timestampValue", instant.toString());
        } else {
            json.addProperty("stringValue", String.valueOf(value));
        }
        return json;
    }

    private static Object readValue(JsonObject value) {
        if (value.has("stringValue")) {
            return value.get("stringValue").getAsString();
        }
        if (value.has("integerValue")) {
            return value.get("integerValue").getAsLong();
        }
        if (value.has("doubleValue")) {
            return value.get("doubleValue").getAsDouble();
        }
        if (value.has("booleanValue")) {
            return value.get("booleanValue").getAsBoolean();
        }
        if (value.has("timestampValue")) {
            return Instant.parse(value.get("timestampValue").getAsString());
        }
        if (value.has("arrayValue")) {
            JsonObject arrayValue = value.getAsJsonObject("arrayValue");
            JsonArray values = arrayValue.has("values") ? arrayValue.getAsJsonArray("values") : new JsonArray();
            return values.asList().stream()
                    .filter(JsonElement::isJsonObject)
                    .map(JsonElement::getAsJsonObject)
                    .map(FirestoreMapper::readValue)
                    .toList();
        }
        return null;
    }
}
