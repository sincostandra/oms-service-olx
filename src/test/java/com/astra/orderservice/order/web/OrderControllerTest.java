package com.astra.orderservice.order.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.astra.orderservice.common.IllegalOrderStateException;
import com.astra.orderservice.common.ItemsImmutableException;
import com.astra.orderservice.common.MissingTransitionDataException;
import com.astra.orderservice.common.OrderNotFoundException;
import com.astra.orderservice.order.domain.LineItem;
import com.astra.orderservice.order.domain.Order;
import com.astra.orderservice.order.domain.OrderStatus;
import com.astra.orderservice.order.service.OrderService;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OrderController.class)
@Import(OrderMapper.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService service;

    @Test
    void createReturns201WithComputedTotal() throws Exception {
        Order order = new Order("Alice", List.of(
                new LineItem("Apple", 3, new BigDecimal("0.50")),
                new LineItem("Bread", 1, new BigDecimal("2.20"))));
        when(service.create(eq("Alice"), anyList())).thenReturn(order);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerName": "Alice",
                                  "items": [
                                    {"productName": "Apple", "quantity": 3, "unitPrice": 0.50},
                                    {"productName": "Bread", "quantity": 1, "unitPrice": 2.20}
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").exists())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.totalAmount").value(3.70));
    }

    @Test
    void createRejectsBlankCustomerName() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerName": "", "items": [{"productName": "Apple", "quantity": 1, "unitPrice": 1.00}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.customerName").exists());
    }

    @Test
    void createRejectsEmptyItems() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerName": "Alice", "items": []}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.items").exists());
    }

    @Test
    void getUnknownReturns404WithErrorShape() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.getById(any())).thenThrow(new OrderNotFoundException(id));

        mockMvc.perform(get("/api/orders/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/orders/" + id));
    }

    @Test
    void createRejectsNegativeQuantity() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerName": "Alice", "items": [{"productName": "Apple", "quantity": -1, "unitPrice": 1.00}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['items[0].quantity']").exists());
    }

    @Test
    void createRejectsClientSuppliedServerFields() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerName": "Alice",
                                  "totalAmount": 0.01,
                                  "items": [{"productName": "Apple", "quantity": 1, "unitPrice": 1.00}]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void updateReturns200WithUpdatedFields() throws Exception {
        Order order = new Order("Bob", List.of(new LineItem("Bread", 2, new BigDecimal("2.20"))));
        when(service.update(any(), eq("Bob"), anyList())).thenReturn(order);

        mockMvc.perform(put("/api/orders/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerName": "Bob", "items": [{"productName": "Bread", "quantity": 2, "unitPrice": 2.20}]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerName").value("Bob"))
                .andExpect(jsonPath("$.totalAmount").value(4.40));
    }

    @Test
    void malformedIdReturns400() throws Exception {
        mockMvc.perform(get("/api/orders/{id}", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void unexpectedErrorReturns500WithoutLeakingDetail() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.getById(id)).thenThrow(new RuntimeException("boom: internal db handle 0xDEAD"));

        mockMvc.perform(get("/api/orders/{id}", id))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }

    @Test
    void listWithSortDelegatesToService() throws Exception {
        when(service.list(eq("highest_total"), eq(0), eq(20)))
                .thenReturn(org.springframework.data.domain.Page.empty());

        mockMvc.perform(get("/api/orders").param("sort", "highest_total"))
                .andExpect(status().isOk());
    }

    @Test
    void listWithUnknownSortReturns400() throws Exception {
        when(service.list(eq("cheapest"), eq(0), eq(20)))
                .thenThrow(new IllegalArgumentException("Unknown sort option 'cheapest'"));

        mockMvc.perform(get("/api/orders").param("sort", "cheapest"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateItemsAfterPaidReturns409() throws Exception {
        when(service.update(any(), any(), anyList()))
                .thenThrow(new ItemsImmutableException(OrderStatus.PAID));

        mockMvc.perform(put("/api/orders/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerName": "Bob", "items": [{"productName": "Bread", "quantity": 2, "unitPrice": 2.20}]}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void updateUnknownReturns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.update(any(), any(), anyList())).thenThrow(new OrderNotFoundException(id));

        mockMvc.perform(put("/api/orders/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerName": "Bob", "items": [{"productName": "Bread", "quantity": 2, "unitPrice": 2.20}]}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteReturns204() throws Exception {
        doNothing().when(service).delete(any());

        mockMvc.perform(delete("/api/orders/{id}", UUID.randomUUID()))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteUnknownReturns404() throws Exception {
        UUID id = UUID.randomUUID();
        doThrow(new OrderNotFoundException(id)).when(service).delete(id);

        mockMvc.perform(delete("/api/orders/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void changeStatusReturns200() throws Exception {
        Order order = new Order("Alice", List.of(new LineItem("Apple", 1, new BigDecimal("1.00"))));
        order.applyStatus(OrderStatus.PAID, null);
        when(service.changeStatus(any(), eq(OrderStatus.PAID), any())).thenReturn(order);

        mockMvc.perform(post("/api/orders/{id}/status", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"PAID\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    void illegalTransitionReturns409() throws Exception {
        when(service.changeStatus(any(), eq(OrderStatus.SHIPPED), any()))
                .thenThrow(new IllegalOrderStateException(OrderStatus.CREATED, OrderStatus.SHIPPED));

        mockMvc.perform(post("/api/orders/{id}/status", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"SHIPPED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void cancelWithoutReasonReturns400() throws Exception {
        when(service.changeStatus(any(), eq(OrderStatus.CANCELLED), any()))
                .thenThrow(new MissingTransitionDataException("A reason is required to cancel an order"));

        mockMvc.perform(post("/api/orders/{id}/status", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"CANCELLED\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownStatusValueReturns400() throws Exception {
        mockMvc.perform(post("/api/orders/{id}/status", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"FLYING\"}"))
                .andExpect(status().isBadRequest());
    }
}
