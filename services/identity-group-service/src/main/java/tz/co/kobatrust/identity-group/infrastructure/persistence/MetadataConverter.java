package tz.co.kobatrust.identity_group.infrastructure.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import java.util.HashMap;
import java.util.Map;

/**
 * Converts Member metadata between domain (Map) and persistence (JSON string) representations.
 * Uses injected ObjectMapper bean for consistent JSON serialization.
 */
@Component
public class MetadataConverter {
    private final ObjectMapper objectMapper;

    public MetadataConverter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Converts a Map of metadata to JSON string for persistence.
     *
     * @param metadata the metadata map to serialize
     * @return JSON string representation, or "{}" if metadata is null/empty
     */
    public String toJson(Map<String, Object> metadata) {
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    /**
     * Converts a JSON string to a Map of metadata for domain model.
     *
     * @param json the JSON string to deserialize
     * @return deserialized Map, or empty Map if JSON is null/empty
     */
    public Map<String, Object> fromJson(String json) {
        try {
            if (json == null || json.isEmpty()) {
                return new HashMap<>();
            }
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (JsonProcessingException e) {
            return new HashMap<>();
        }
    }
}
