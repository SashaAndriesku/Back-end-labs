package org.example.orderservice;

import org.example.common.dto.NotificationResponse;
import org.example.orderservice.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@SpringBootTest
class OrderServiceApplicationTests {

    @TestConfiguration
    static class MockClientConfig {
        static MockRestServiceServer mockServer;

        @Bean
        @Primary
        RestClient testRestClient() {
            RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:8082");
            mockServer = MockRestServiceServer.bindTo(builder).build();
            return builder.build();
        }
    }

    @Autowired
    private OrderService orderService;

    @Test
    void shouldCreateOrderAndNotify() {
        String jsonResponse = """
                {
                  "orderNumber": "ORD-2026",
                  "status": "SENT",
                  "details": "Notification delivered to buyer@example.com"
                }
                """;

        MockClientConfig.mockServer
                .expect(requestTo("http://localhost:8082/api/notifications"))
                .andRespond(withSuccess(jsonResponse, MediaType.APPLICATION_JSON));

        NotificationResponse response = orderService.createOrder("ORD-2026", "buyer@example.com");

        MockClientConfig.mockServer.verify();
        assertNotNull(response);
        assertEquals("ORD-2026", response.getOrderNumber());
        assertEquals("SENT", response.getStatus());
    }
}