package ol1v3.packanalytics;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PackVersionTest {
    @Test
    void readsForgeToml() {
        assertEquals("v64.2", PackVersion.parseToml("[general]\n\tmodpackName = \"Better MC\"\n\tmodpackVersion = \"v64.2\"\n"));
    }

    @Test
    void readsNewJsonWithValueObjects() {
        String json = "{\n  \"modpackName\": {\n    \"value\": \"Better MC [BMC6] \",\n    \"comments\": [\"The name\"]\n  },\n"
            + "  \"modpackVersion\": {\n    \"value\": \"v12\",\n    \"comments\": [\n      \"The version of the modpack\"\n    ]\n  }\n}";
        assertEquals("v12", PackVersion.parseJson(json));
    }

    @Test
    void readsOldFlatJson() {
        assertEquals("v27", PackVersion.parseJson("{\"projectID\": 826731, \"modpackVersion\": \"v27\", \"useMetadata\": false}"));
    }

    @Test
    void missingIsEmpty() {
        assertEquals("", PackVersion.parseToml(""));
        assertEquals("", PackVersion.parseJson("{}"));
    }

    @Test
    void jsonEscapes() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("a", "x\"y\\z\n");
        m.put("n", 5);
        assertEquals("{\"a\":\"x\\\"y\\\\z\\u000a\",\"n\":5}", Telemetry.toJson(m));
    }
}
