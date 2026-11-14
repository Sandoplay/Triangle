package chnu.edu.inno.controller;

import chnu.edu.inno.model.Item;
import chnu.edu.inno.repository.ItemRepository;
import chnu.edu.inno.service.ItemService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Standalone MockMvc test: checks routes, HTTP statuses and the JSON envelope without MongoDB. */
class ItemControllerTest {

    private ItemRepository repository;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(ItemRepository.class);
        mvc = MockMvcBuilders.standaloneSetup(new ItemController(new ItemService(repository))).build();
    }

    private Item item(String id) {
        Item item = new Item("Milk", "000001", 1);
        item.setId(id);
        return item;
    }

    @Test
    void getById_200() throws Exception {
        when(repository.findById("1")).thenReturn(Optional.of(item("1")));

        mvc.perform(get("/api/v1/items/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.code").value(200))
                .andExpect(jsonPath("$.meta.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value("1"));
    }

    @Test
    void getById_404() throws Exception {
        when(repository.findById("x")).thenReturn(Optional.empty());

        mvc.perform(get("/api/v1/items/x"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.meta.success").value(false))
                .andExpect(jsonPath("$.meta.errorMessage").value("Item not found"));
    }

    @Test
    void getPage_defaults() throws Exception {
        when(repository.findAll(any(Pageable.class)))
                .thenAnswer(inv -> new PageImpl<>(List.of(item("1")), inv.getArgument(0), 1));

        mvc.perform(get("/api/v1/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.size").value(5))
                .andExpect(jsonPath("$.meta.number").value(0))
                .andExpect(jsonPath("$.meta.totalPages").value(1))
                .andExpect(jsonPath("$.meta.first").value(true))
                .andExpect(jsonPath("$.meta.last").value(true));
    }

    @Test
    void getPage_badParams_400() throws Exception {
        mvc.perform(get("/api/v1/items?page=-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.meta.success").value(false));
        mvc.perform(get("/api/v1/items?size=0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_201() throws Exception {
        when(repository.save(any(Item.class))).thenAnswer(inv -> {
            Item i = inv.getArgument(0);
            i.setId("new");
            return i;
        });

        mvc.perform(post("/api/v1/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Tea\",\"code\":\"9\",\"quantity\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.meta.code").value(201))
                .andExpect(jsonPath("$.data[0].id").value("new"));
    }

    @Test
    void create_invalid_400() throws Exception {
        mvc.perform(post("/api/v1/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"code\":\"9\",\"quantity\":2}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.meta.success").value(false));
        mvc.perform(post("/api/v1/items"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void update_404() throws Exception {
        when(repository.existsById("nope")).thenReturn(false);

        mvc.perform(put("/api/v1/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"nope\",\"name\":\"Tea\",\"code\":\"9\",\"quantity\":2}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void delete_200_and_404() throws Exception {
        when(repository.findById("1")).thenReturn(Optional.of(item("1")));
        when(repository.findById("2")).thenReturn(Optional.empty());

        mvc.perform(delete("/api/v1/items/1")).andExpect(status().isOk());
        mvc.perform(delete("/api/v1/items/2")).andExpect(status().isNotFound());
    }
}
