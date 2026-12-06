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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.StringToClassMapItem;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@AllArgsConstructor
@RequestMapping("api/v1/items")
@Tag(name = "Items", description = "CRUD operations for items. Every response is wrapped in ApiResponse { meta, data }")
public class ItemController {

    private final ItemService itemService;

    // ---------- examples for Swagger, reused by several routes ----------

    private static final String ONE_ITEM = """
            {
              "meta": { "code": 200, "success": true, "errorMessage": null },
              "data": [{ "id": "665f1c2e9b1d4a3b8c7e1a10", "name": "Milk", "code": "000001", "quantity": 1 }]
            }
            """;

    private static final String NOT_FOUND = """
            {
              "meta": {
                "code": 404,
                "success": false,
                "errorMessage": "Item with id 665f1c2e9b1d4a3b8c7e1a10 not found"
              },
              "data": null
            }
            """;

    private static final String EMPTY_NAME = """
            {
              "meta": { "code": 400, "success": false, "errorMessage": "Name must not be empty" },
              "data": null
            }
            """;

    private static final String NEGATIVE_QUANTITY = """
            {
              "meta": { "code": 400, "success": false, "errorMessage": "Quantity cannot be negative" },
              "data": null
            }
            """;

    @GetMapping("/{id}")
    @Operation(
            summary = "Get item by id",
            description = "Returns one item wrapped in ApiResponse. If there is no item with this id, returns meta with code 404 and data = null."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Item found",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object", properties = {
                                    @StringToClassMapItem(key = "meta", value = BaseMetaData.class),
                                    @StringToClassMapItem(key = "data", value = Item.class)
                            }),
                            examples = @ExampleObject(name = "itemFound", summary = "Item found", value = ONE_ITEM)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Item not found",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object", properties = {
                                    @StringToClassMapItem(key = "meta", value = BaseMetaData.class)
                            }),
                            examples = @ExampleObject(name = "itemNotFound", summary = "Item not found", value = NOT_FOUND)
                    )
            )
    })
    public ResponseEntity<ApiResponse<BaseMetaData, Item>> getItemById(
            @Parameter(description = "Path variable. MongoDB id of the item", required = true,
                    example = "665f1c2e9b1d4a3b8c7e1a10")
            @PathVariable String id) {
        return toResponseEntity(itemService.getItemById(id));
    }

    @GetMapping()
    @Operation(
            summary = "Get all items",
            description = "Returns all items from the database in one list, without pagination. Use /page for big collections."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Success. List of all items (can be empty)",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object", properties = {
                                    @StringToClassMapItem(key = "meta", value = BaseMetaData.class),
                                    @StringToClassMapItem(key = "data", value = Item[].class)
                            }),
                            examples = @ExampleObject(name = "allItems", summary = "All items", value = """
                                    {
                                      "meta": { "code": 200, "success": true, "errorMessage": null },
                                      "data": [
                                        { "id": "665f1c2e9b1d4a3b8c7e1a10", "name": "Milk", "code": "000001", "quantity": 1 },
                                        { "id": "665f1c2e9b1d4a3b8c7e1a11", "name": "Bread", "code": "00002", "quantity": 2 }
                                      ]
                                    }
                                    """)
                    )
            )
    })
    public ResponseEntity<ApiResponse<BaseMetaData, Item>> getAllItems() {
        return toResponseEntity(itemService.getAllItems());
    }

    @PostMapping
    @Operation(
            summary = "Create item",
            description = "Creates a new item. Id is generated by MongoDB if it is not given. Name must not be empty, quantity must not be negative."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "201",
                    description = "Item created",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object", properties = {
                                    @StringToClassMapItem(key = "meta", value = BaseMetaData.class),
                                    @StringToClassMapItem(key = "data", value = Item.class)
                            }),
                            examples = @ExampleObject(name = "itemCreated", summary = "Item created", value = """
                                    {
                                      "meta": { "code": 201, "success": true, "errorMessage": null },
                                      "data": [{ "id": "665f1c2e9b1d4a3b8c7e1a10", "name": "Laptop", "code": "LPT-001", "quantity": 15 }]
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid data: empty name or negative quantity",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object", properties = {
                                    @StringToClassMapItem(key = "meta", value = BaseMetaData.class)
                            }),
                            examples = {
                                    @ExampleObject(name = "emptyName", summary = "Empty name", value = EMPTY_NAME),
                                    @ExampleObject(name = "negativeQuantity", summary = "Negative quantity", value = NEGATIVE_QUANTITY)
                            }
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Item with this id already exists",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object", properties = {
                                    @StringToClassMapItem(key = "meta", value = BaseMetaData.class)
                            }),
                            examples = @ExampleObject(name = "alreadyExists", summary = "Duplicate id", value = """
                                    {
                                      "meta": {
                                        "code": 409,
                                        "success": false,
                                        "errorMessage": "Item with id 665f1c2e9b1d4a3b8c7e1a10 already exists"
                                      },
                                      "data": null
                                    }
                                    """)
                    )
            )
    })
    public ResponseEntity<ApiResponse<BaseMetaData, Item>> createItem(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Item to create. Audit fields are filled by the server",
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Item.class),
                            examples = @ExampleObject(name = "newItem", summary = "New item", value = """
                                    { "name": "Laptop", "code": "LPT-001", "quantity": 15 }
                                    """)
                    )
            )
            @RequestBody Item item) {
        return toResponseEntity(itemService.createItem(item));
    }

    @PutMapping("/{id}")
    @Operation(
            summary = "Update item",
            description = "Replaces name, code and quantity of the item with the given id. The id in the body is ignored, the path id is used."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Item updated",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object", properties = {
                                    @StringToClassMapItem(key = "meta", value = BaseMetaData.class),
                                    @StringToClassMapItem(key = "data", value = Item.class)
                            }),
                            examples = @ExampleObject(name = "itemUpdated", summary = "Item updated", value = """
                                    {
                                      "meta": { "code": 200, "success": true, "errorMessage": null },
                                      "data": [{ "id": "665f1c2e9b1d4a3b8c7e1a10", "name": "Laptop Pro", "code": "LPT-002", "quantity": 7 }]
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid data: empty name or negative quantity",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object", properties = {
                                    @StringToClassMapItem(key = "meta", value = BaseMetaData.class)
                            }),
                            examples = {
                                    @ExampleObject(name = "emptyName", summary = "Empty name", value = EMPTY_NAME),
                                    @ExampleObject(name = "negativeQuantity", summary = "Negative quantity", value = NEGATIVE_QUANTITY)
                            }
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Item not found",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object", properties = {
                                    @StringToClassMapItem(key = "meta", value = BaseMetaData.class)
                            }),
                            examples = @ExampleObject(name = "itemNotFound", summary = "Item not found", value = NOT_FOUND)
                    )
            )
    })
    public ResponseEntity<ApiResponse<BaseMetaData, Item>> updateItem(
            @Parameter(description = "Path variable. MongoDB id of the item to update", required = true,
                    example = "665f1c2e9b1d4a3b8c7e1a10")
            @PathVariable String id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "New values of the item",
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Item.class),
                            examples = @ExampleObject(name = "updatedItem", summary = "Updated item", value = """
                                    { "name": "Laptop Pro", "code": "LPT-002", "quantity": 7 }
                                    """)
                    )
            )
            @RequestBody Item item) {
        item.setId(id);
        return toResponseEntity(itemService.updateItem(item));
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Delete item by id",
            description = "Deletes the item with the given id. Returns meta only, data is null."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Item deleted",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object", properties = {
                                    @StringToClassMapItem(key = "meta", value = BaseMetaData.class)
                            }),
                            examples = @ExampleObject(name = "itemDeleted", summary = "Item deleted", value = """
                                    {
                                      "meta": { "code": 200, "success": true, "errorMessage": null },
                                      "data": null
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Item not found",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object", properties = {
                                    @StringToClassMapItem(key = "meta", value = BaseMetaData.class)
                            }),
                            examples = @ExampleObject(name = "itemNotFound", summary = "Item not found", value = NOT_FOUND)
                    )
            )
    })
    public ResponseEntity<ApiResponse<BaseMetaData, Item>> deleteItem(
            @Parameter(description = "Path variable. MongoDB id of the item to delete", required = true,
                    example = "665f1c2e9b1d4a3b8c7e1a10")
            @PathVariable String id) {
        return toResponseEntity(itemService.deleteItemById(id));
    }

    private <M extends BaseMetaData> ResponseEntity<ApiResponse<M, Item>> toResponseEntity(ApiResponse<M, Item> response) {
        return ResponseEntity.status(response.getMeta().getCode()).body(response);
    }

    //----------------  More ---------------------------

    @GetMapping("/page")
    @Operation(
            method = "GET",
            summary = "Get  ALL items, ASC, PAGEABLE. Default 5 items per page",
            description = "Fetch a PAGE of items  by page number and size "
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Success. Return page of items",
                    content = {
                            @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(
                                            type = "object",
                                            properties = {
                                                    @StringToClassMapItem(key = "meta", value = PaginationMetaData.class),
                                                    @StringToClassMapItem(key = "data", value = Item.class)
                                            }
                                    )
                            )
                    }
            )
    })
    public ApiResponse<PaginationMetaData, Item> getItemsPage(
            @Parameter(description = "Request parameter. Page of paginated result. Cannot be less than zero")
            @RequestParam(name = "page", defaultValue = "0", required = false) Integer page,
            @Parameter(description = "Request parameter. Size of paginated page result. Cannot be less than zero")
            @RequestParam(name = "size", defaultValue = "5", required = false) Integer size
    ) {
        return itemService.getPage(page, size);
    }





}
