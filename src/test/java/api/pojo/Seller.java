package api.pojo;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Represents a single seller from /sales/v1/metrics/{metricName} or
 * /listings/2021-08-01/items response.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Seller {

    @JsonProperty("sellerId")
    private String sellerId;

    @JsonProperty("metricId")
    private String metricId;

    @JsonProperty("marketplaceId")
    private String marketplaceId;

    @JsonProperty("value")
    private String value;

    @JsonProperty("valueType")
    private String valueType;

    @JsonProperty("date")
    private String date;

    @JsonProperty("status")
    private String status;

    @JsonProperty("asin")
    private String asin;

    @JsonProperty("sku")
    private String sku;

    @JsonProperty("title")
    private String title;

    @JsonProperty("price")
    private String price;

    @JsonProperty("currency")
    private String currency;

    @JsonProperty("listings")
    private List<Object> listings;

    @Override
    public String toString() {
        return "Seller{id=" + sellerId + ", metric=" + metricId
                + ", value=" + value + ", date=" + date + "}";
    }
}
