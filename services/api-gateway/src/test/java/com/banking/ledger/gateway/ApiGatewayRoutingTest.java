package com.banking.ledger.gateway;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiGatewayRoutingTest {

    @Autowired
    private RouteLocator routeLocator;

    @Test
    @DisplayName("API Gateway should successfully configure all core microservice routes")
    void testRoutesConfigured() {
        assertThat(routeLocator).isNotNull();
        var routes = routeLocator.getRoutes().collectList().block();
        assertThat(routes).isNotEmpty();
        assertThat(routes).anyMatch(r -> r.getId().equals("auth-service-route"));
        assertThat(routes).anyMatch(r -> r.getId().equals("ledger-transfers-route"));
        assertThat(routes).anyMatch(r -> r.getId().equals("notification-ws-route"));
    }
}
