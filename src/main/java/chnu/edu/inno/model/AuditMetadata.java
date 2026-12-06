package chnu.edu.inno.model;


/*
  @author   Sandoplay
  @project   inno
  @class  AuditMetadata
  @version  1.0.0
  @since 29/10/2026
*/

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import java.time.LocalDateTime;

@Data
public abstract class AuditMetadata {
    @CreatedDate
    @Schema(description = "Set by the server when the item is created", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime createdDate;
    @CreatedBy
    @Schema(description = "User who created the item, set by the server", accessMode = Schema.AccessMode.READ_ONLY)
    private String createdBy;
    @LastModifiedDate
    @Schema(description = "Set by the server on every change", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime lastModifiedDate;
    @LastModifiedBy
    @Schema(description = "User who changed the item last, set by the server", accessMode = Schema.AccessMode.READ_ONLY)
    private String lastModifiedBy;
}
