package api.pojo.place;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlaceResponse {
    private String status;
    private String place_id;
    private String scope;
    private String reference;
    private String id;
}
