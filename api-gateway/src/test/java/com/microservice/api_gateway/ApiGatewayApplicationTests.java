package com.microservice.api_gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.cloud.gateway.route.RouteDefinitionLocator;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = "eureka.client.enabled=false")
class ApiGatewayApplicationTests {

	@Autowired
	private RouteDefinitionLocator routeDefinitionLocator;

	@Test
	void contextLoads() {
	}

	@Test
	void routesAreLoadedFromConfiguration() {
		Map<String, String> routes = routeDefinitionLocator.getRouteDefinitions()
				.collectMap(RouteDefinition::getId, route -> route.getUri().toString())
				.block();

		assertEquals(3, routes.size());
		assertEquals("lb://user-service", routes.get("user-service"));
		assertEquals("lb://resource-service", routes.get("resource-service"));
		assertEquals("lb://booking-service", routes.get("booking-service"));
	}

}
