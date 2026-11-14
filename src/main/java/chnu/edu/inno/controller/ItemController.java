package chnu.edu.inno.controller;


/*
  @author   george
  @project   inno
  @class  ItemController
  @version  1.0.0
  @since 27/09/2026 - 19.09
*/

import chnu.edu.inno.model.Item;
import chnu.edu.inno.model.dto.response.ApiResponse;
import chnu.edu.inno.model.dto.response.BaseMetaData;
import chnu.edu.inno.model.dto.response.PaginationMetaData;
import chnu.edu.inno.service.ItemService;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@AllArgsConstructor
@RequestMapping("api/v1/items")
public class ItemController {

    private final ItemService itemService;

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BaseMetaData, Item>> getItemById(@PathVariable String id) {
        return toResponse(itemService.getItemById(id));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PaginationMetaData, Item>> getItems(
            @RequestParam(name = "page", defaultValue = "0") Integer page,
            @RequestParam(name = "size", defaultValue = "5") Integer size) {
        return toResponse(itemService.getItemsPage(page, size));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BaseMetaData, Item>> createItem(@RequestBody(required = false) Item item) {
        return toResponse(itemService.createItem(item));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<BaseMetaData, Item>> updateItem(@RequestBody(required = false) Item item) {
        return toResponse(itemService.updateItem(item));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<BaseMetaData, Item>> deleteItem(@PathVariable String id) {
        return toResponse(itemService.deleteItemById(id));
    }

    /** The HTTP status of the response always matches meta.code. */
    private <M extends BaseMetaData, D> ResponseEntity<ApiResponse<M, D>> toResponse(ApiResponse<M, D> response) {
        return ResponseEntity.status(response.getMeta().getCode()).body(response);
    }
}
