package chnu.edu.inno.model.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.List;

/**
 * Single envelope returned by every controller method.
 * {@code data} is always a list (one element for "get by id"); it is {@code null} on errors.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
public class ApiResponse<M extends BaseMetaData, D> {
    private M meta;
    private List<D> data;

    public static <M extends BaseMetaData, D> ApiResponse<M, D> of(M meta, List<D> data) {
        return new ApiResponse<>(meta, data);
    }

    public static <D> ApiResponse<BaseMetaData, D> single(int code, D item) {
        return new ApiResponse<>(new BaseMetaData(code, true, null), List.of(item));
    }

    public static <M extends BaseMetaData, D> ApiResponse<M, D> error(M meta) {
        return new ApiResponse<>(meta, null);
    }

    public static <D> ApiResponse<BaseMetaData, D> error(int code, String message) {
        return new ApiResponse<>(new BaseMetaData(code, false, message), null);
    }
}
