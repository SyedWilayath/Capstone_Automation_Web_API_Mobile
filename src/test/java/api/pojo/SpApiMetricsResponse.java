package api.pojo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response body for GET /sales/v1/metrics/{metricName}
 * Example request:
 *   GET /sales/v1/metrics/UnshippedAndUnreceivedOrders
 *   Headers: x-amz-marketplace-Id: ATVPDKIKX0DER
 *
 * Example response:
 * {
 *   "metricName": "UnshippedAndUnreceivedOrders",
 *   "marketplaceId": "ATVPDKIKX0DER",
 *   "metricQualifiers": { ... },
 *   "dataStartTime": "2026-01-01T00:00:00Z",
 *   "dataEndTime": "2026-01-07T00:00:00Z",
 *   "metrics": [
 *     { "values": [ {"timestamp": "...", "value": 5}, ... ] }
 *   ]
 * }
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SpApiMetricsResponse {

    @JsonProperty("metricName")
    private String metricName;

    @JsonProperty("marketplaceId")
    private String marketplaceId;

    @JsonProperty("metricQualifiers")
    private MetricQualifiers metricQualifiers;

    @JsonProperty("dataStartTime")
    private String dataStartTime;

    @JsonProperty("dataEndTime")
    private String dataEndTime;

    @JsonProperty("metrics")
    private List<MetricSeries> metrics;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MetricQualifiers {
        @JsonProperty("sellerId") private String sellerId;
        @JsonProperty("orderId") private String orderId;
        @JsonProperty("asin")   private String asin;
        @JsonProperty("sku")    private String sku;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MetricSeries {
        @JsonProperty("values")
        private List<DataPoint> values;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DataPoint {
        @JsonProperty("timestamp")
        private String timestamp;

        @JsonProperty("value")
        private double value;
    }

    public int totalDataPoints() {
        return metrics == null ? 0
                : metrics.stream().mapToInt(s -> s.getValues() != null ? s.getValues().size() : 0).sum();
    }
}
