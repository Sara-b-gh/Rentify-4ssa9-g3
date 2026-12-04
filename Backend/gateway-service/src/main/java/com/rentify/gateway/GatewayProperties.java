package com.rentify.gateway;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Map;

/** rentify.gateway.services : nom du microservice -> adresse (http://... ou lb://nom-eureka). */
@ConfigurationProperties(prefix = "rentify.gateway")
public class GatewayProperties {

    private Map<String, String> services = new LinkedHashMap<>();

    public Map<String, String> getServices() { return services; }
    public void setServices(Map<String, String> services) { this.services = services; }
}
