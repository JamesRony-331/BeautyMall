package com.wzbc.BeautyMall.Service;

import com.wzbc.BeautyMall.Exception.BusinessException;
import com.wzbc.BeautyMall.Service.impl.CartServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(CartIntegrationTests.Config.class)
@TestExecutionListeners(listeners = DependencyInjectionTestExecutionListener.class,
        mergeMode = TestExecutionListeners.MergeMode.REPLACE_DEFAULTS)
class CartIntegrationTests {
    @Configuration
    @Import({ProductSkuIntegrationTests.Config.class, CartServiceImpl.class,
            com.wzbc.BeautyMall.Controller.CartController.class})
    static class Config { }
    @Autowired private JdbcTemplate jdbc;
    @Autowired private CartService service;
    @Autowired private com.wzbc.BeautyMall.Controller.CartController controller;

    @BeforeEach void setup() {
        jdbc.execute("DROP ALL OBJECTS");
        jdbc.execute("CREATE TABLE sys_user (id BIGINT PRIMARY KEY)");
        jdbc.update("INSERT INTO sys_user VALUES (1),(2)");
        jdbc.execute("CREATE TABLE product (id BIGINT PRIMARY KEY, cover_image VARCHAR(500))");
        jdbc.execute("CREATE TABLE product_sku (id BIGINT PRIMARY KEY, product_id BIGINT, sku_code VARCHAR(64), sku_name VARCHAR(200), barcode VARCHAR(64), spec_values VARCHAR(4000), image_url VARCHAR(500), price DECIMAL(10,2), stock INT, status INT, sort_order INT, created_at TIMESTAMP, updated_at TIMESTAMP)");
        jdbc.update("INSERT INTO product_sku (id,stock,status) VALUES (10,20,1),(11,20,1),(12,20,0)");
        jdbc.execute("CREATE TABLE cart_item (id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL, sku_id BIGINT NOT NULL, quantity INT NOT NULL, created_at TIMESTAMP NOT NULL, updated_at TIMESTAMP NOT NULL, UNIQUE(user_id,sku_id))");
    }

    @Test void repeatedSkuAccumulatesAndPreservesIdentity() {
        Long id = service.addItem(1L, 10L, 2);
        var created = service.listItems(1L).getFirst().getCreatedAt();
        assertEquals(id, service.addItem(1L, 10L, 3));
        var items = service.listItems(1L);
        assertEquals(1, items.size());
        assertEquals(5, items.getFirst().getQuantity());
        assertEquals(created, items.getFirst().getCreatedAt());
    }

    @Test void separatesUsersAndSkusAndProtectsOwnership() {
        Long id = service.addItem(1L, 10L, 2);
        service.addItem(1L, 11L, 1);
        service.addItem(2L, 10L, 4);
        assertEquals(2, service.listItems(1L).size());
        assertEquals(4, service.listItems(2L).getFirst().getQuantity());
        assertThrows(BusinessException.class, () -> service.updateQuantity(2L, id, 7));
        assertThrows(BusinessException.class, () -> service.deleteItem(2L, id));
        service.updateQuantity(1L, id, 6);
        assertEquals(6, jdbc.queryForObject("SELECT quantity FROM cart_item WHERE id=?", Integer.class, id));
        service.deleteItem(1L, id);
        assertEquals(1, service.listItems(1L).size());
    }

    @Test void rejectsInvalidQuantityUnavailableSkuAndExcessStock() {
        assertThrows(BusinessException.class, () -> service.addItem(1L, 10L, 0));
        assertThrows(BusinessException.class, () -> service.addItem(1L, 10L, null));
        assertThrows(BusinessException.class, () -> service.addItem(1L, 99L, 1));
        assertThrows(BusinessException.class, () -> service.addItem(1L, 12L, 1));
        Long id = service.addItem(1L, 10L, 15);
        assertThrows(BusinessException.class, () -> service.addItem(1L, 10L, 6));
        assertThrows(BusinessException.class, () -> service.addItem(1L, 10L, Integer.MAX_VALUE));
        assertThrows(BusinessException.class, () -> service.updateQuantity(1L, id, -1));
        assertThrows(BusinessException.class, () -> service.updateQuantity(1L, id, 21));
        assertEquals(15, service.listItems(1L).getFirst().getQuantity());
    }

    @Test void concurrentFirstAddsCreateOneRowWithoutLosingQuantity() throws Exception {
        var ready = new java.util.concurrent.CountDownLatch(4);
        var start = new java.util.concurrent.CountDownLatch(1);
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(4)) {
            var tasks = new java.util.ArrayList<java.util.concurrent.Future<Long>>();
            for (int i = 0; i < 4; i++) {
                tasks.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return service.addItem(1L, 10L, 1);
                }));
            }
            assertTrue(ready.await(5, java.util.concurrent.TimeUnit.SECONDS));
            start.countDown();
            Long first = tasks.getFirst().get(10, java.util.concurrent.TimeUnit.SECONDS);
            for (var task : tasks) assertEquals(first, task.get(10, java.util.concurrent.TimeUnit.SECONDS));
        } finally {
            start.countDown();
        }
        assertEquals(1, service.listItems(1L).size());
        assertEquals(4, service.listItems(1L).getFirst().getQuantity());
    }

    @Test void httpUsesLoggedInUserAndReturnsUnifiedValidationErrors() throws Exception {
        var mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new com.wzbc.BeautyMall.Controller.AGlobalExceptionHandlerController()).build();
        var context = org.springframework.security.core.context.SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                "1", null, java.util.List.of()));
        org.springframework.security.core.context.SecurityContextHolder.setContext(context);
        try {
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/cart")
                            .contentType("application/json").content("{\"skuId\":10,\"quantity\":2,\"userId\":2}"))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.code").value(200));
            assertEquals(1, service.listItems(1L).size());
            assertTrue(service.listItems(2L).isEmpty());
            service.addItem(2L, 11L, 4);
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/cart").param("userId", "1"))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.code").value(200))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.length()").value(1))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data[0].userId").value(1));
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/cart").param("userId", "2"))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.code").value(600));
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/cart"))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.length()").value(1));
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/cart")
                            .contentType("application/json").content("{\"skuId\":10,\"quantity\":0}"))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.code").value(600));
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/cart")
                            .contentType("application/json").content("{\"skuId\":99,\"quantity\":1}"))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.code").value(600));
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
    }
}
