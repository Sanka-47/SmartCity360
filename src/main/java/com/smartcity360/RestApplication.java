package com.smartcity360;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

/**
 * Jakarta REST Application Configurator.
 * Publishes all endpoints under the "/api" context path.
 */
@ApplicationPath("/api")
public class RestApplication extends Application {
}
