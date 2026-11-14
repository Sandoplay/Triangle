package chnu.edu.inno.service;

import chnu.edu.inno.model.Item;
import chnu.edu.inno.model.dto.response.ApiResponse;
import chnu.edu.inno.model.dto.response.BaseMetaData;
import chnu.edu.inno.model.dto.response.PaginationMetaData;
import chnu.edu.inno.repository.ItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ItemServiceTest {

    private ItemRepository repository;
    private ItemService service;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(ItemRepository.class);
        service = new ItemService(repository);
    }

    private Item item(String id) {
        Item item = new Item("Milk", "000001", 1);
        item.setId(id);
        return item;
    }

    // ---- get one ----

    @Test
    void getById_found() {
        when(repository.findById("1")).thenReturn(Optional.of(item("1")));

        ApiResponse<BaseMetaData, Item> r = service.getItemById("1");

        assertEquals(200, r.getMeta().getCode());
        assertTrue(r.getMeta().isSuccess());
        assertEquals(1, r.getData().size());
    }

    @Test
    void getById_notFound() {
        when(repository.findById("x")).thenReturn(Optional.empty());

        ApiResponse<BaseMetaData, Item> r = service.getItemById("x");

        assertEquals(404, r.getMeta().getCode());
        assertFalse(r.getMeta().isSuccess());
        assertEquals("Item not found", r.getMeta().getErrorMessage());
        assertNull(r.getData());
    }

    // ---- pagination ----

    @Test
    void page_ok() {
        List<Item> content = List.of(item("1"), item("2"));
        when(repository.findAll(any(Pageable.class)))
                .thenAnswer(inv -> new PageImpl<>(content, inv.getArgument(0), 5));

        ApiResponse<PaginationMetaData, Item> r = service.getItemsPage(0, 2);

        assertEquals(200, r.getMeta().getCode());
        assertTrue(r.getMeta().isSuccess());
        assertEquals(0, r.getMeta().getNumber());
        assertEquals(2, r.getMeta().getSize());
        assertEquals(5, r.getMeta().getTotalElements());
        assertEquals(3, r.getMeta().getTotalPages());
        assertTrue(r.getMeta().isFirst());
        assertFalse(r.getMeta().isLast());
        assertEquals(2, r.getData().size());
    }

    @Test
    void page_negativePage_400() {
        ApiResponse<PaginationMetaData, Item> r = service.getItemsPage(-1, 5);
        assertEquals(400, r.getMeta().getCode());
        assertFalse(r.getMeta().isSuccess());
        verifyNoInteractions(repository);
    }

    @Test
    void page_zeroSize_400() {
        assertEquals(400, service.getItemsPage(0, 0).getMeta().getCode());
        assertEquals(400, service.getItemsPage(0, -3).getMeta().getCode());
    }

    @Test
    void page_outOfRange_404() {
        when(repository.findAll(any(Pageable.class)))
                .thenAnswer(inv -> new PageImpl<>(List.<Item>of(), inv.getArgument(0), 5));

        ApiResponse<PaginationMetaData, Item> r = service.getItemsPage(10, 2);

        assertEquals(404, r.getMeta().getCode());
        assertFalse(r.getMeta().isSuccess());
        assertNotNull(r.getMeta().getErrorMessage());
        assertNull(r.getData());
    }

    @Test
    void page_emptyDb_404() {
        when(repository.findAll(any(Pageable.class)))
                .thenAnswer(inv -> new PageImpl<>(List.<Item>of(), inv.getArgument(0), 0));

        assertEquals(404, service.getItemsPage(0, 5).getMeta().getCode());
    }

    // ---- create ----

    @Test
    void create_ok_201_andIgnoresClientId() {
        when(repository.save(any(Item.class))).thenAnswer(inv -> {
            Item i = inv.getArgument(0);
            i.setId("generated");
            return i;
        });
        Item in = item("client-id");

        ApiResponse<BaseMetaData, Item> r = service.createItem(in);

        assertEquals(201, r.getMeta().getCode());
        assertTrue(r.getMeta().isSuccess());
        assertEquals("generated", r.getData().get(0).getId());
    }

    @Test
    void create_invalid_400() {
        assertEquals(400, service.createItem(null).getMeta().getCode());
        assertEquals(400, service.createItem(new Item(" ", "1", 1)).getMeta().getCode());
        assertEquals(400, service.createItem(new Item("a", null, 1)).getMeta().getCode());
        assertEquals(400, service.createItem(new Item("a", "1", -1)).getMeta().getCode());
        verify(repository, never()).save(any());
    }

    // ---- update ----

    @Test
    void update_ok_200() {
        when(repository.existsById("1")).thenReturn(true);
        when(repository.save(any(Item.class))).thenAnswer(inv -> inv.getArgument(0));

        ApiResponse<BaseMetaData, Item> r = service.updateItem(item("1"));

        assertEquals(200, r.getMeta().getCode());
        assertTrue(r.getMeta().isSuccess());
    }

    @Test
    void update_notFound_404() {
        when(repository.existsById("1")).thenReturn(false);

        ApiResponse<BaseMetaData, Item> r = service.updateItem(item("1"));

        assertEquals(404, r.getMeta().getCode());
        assertFalse(r.getMeta().isSuccess());
        verify(repository, never()).save(any());
    }

    @Test
    void update_invalid_400() {
        assertEquals(400, service.updateItem(null).getMeta().getCode());
        assertEquals(400, service.updateItem(item(null)).getMeta().getCode());
        assertEquals(400, service.updateItem(new Item("", "1", 1)).getMeta().getCode());
    }

    // ---- delete ----

    @Test
    void delete_ok_200() {
        when(repository.findById("1")).thenReturn(Optional.of(item("1")));

        ApiResponse<BaseMetaData, Item> r = service.deleteItemById("1");

        assertEquals(200, r.getMeta().getCode());
        assertTrue(r.getMeta().isSuccess());
        verify(repository).deleteById("1");
    }

    @Test
    void delete_notFound_404() {
        when(repository.findById("1")).thenReturn(Optional.empty());

        ApiResponse<BaseMetaData, Item> r = service.deleteItemById("1");

        assertEquals(404, r.getMeta().getCode());
        assertFalse(r.getMeta().isSuccess());
        verify(repository, never()).deleteById(any());
    }
}
