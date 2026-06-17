package co.com.bancolombia.api.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AddProductRequest {
    private String name;
    private int stock;
}
