package chnu.edu.inno.model;


/*
  @author   george
  @project   inno
  @class  Item
  @version  1.0.0 
  @since 27/09/2026 - 18.59
*/

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Objects;

@Document
@Schema(description = "Item stored in the database")
@Data
@NoArgsConstructor
@AllArgsConstructor
@ToString(callSuper = true)
public class Item extends AuditMetadata {
    @Id
    @Schema(description = "MongoDB id, generated on create", example = "665f1c2e9b1d4a3b8c7e1a10")
    private String id;
    @Schema(description = "Item name, must not be empty", example = "Laptop", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;
    @Schema(description = "Item code", example = "LPT-001")
    private String code;
    @Schema(description = "Quantity in stock, cannot be negative", example = "15", minimum = "0")
    private  int quantity;

    public Item(String name, String code, int quantity) {
        this.name = name;
        this.code = code;
        this.quantity = quantity;
    }

    @Override
    public final boolean equals(Object o) {
        if (!(o instanceof Item item)) return false;

        return Objects.equals(getId(), item.getId());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(getId());
    }
}
