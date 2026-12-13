package api.pojo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * OAuth2 token response from Amazon LWA endpoint.
 * Used for both Client Credentials and Refresh Token grants.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AuthorizationResponse {

    @JsonProperty("access_token")
    private String accessToken;

    @JsonProperty("token_type")
    private String tokenType;

    @JsonProperty("expires_in")
    private int expiresIn;

    @JsonProperty("refresh_token")
    private String refreshToken;

    public boolean isValid() {
        return accessToken != null && !accessToken.isBlank() && expiresIn > 0;
    }

    @Override
    public String toString() {
        return "AuthorizationResponse{type=" + tokenType + ", expires_in=" + expiresIn + "}";
    }
}
