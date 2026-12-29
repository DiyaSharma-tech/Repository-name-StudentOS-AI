package com.studentos.placement.controller;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class PlacementAdminControllerSecurityTest {

    @Test
    void placementAdminEndpointsRequirePlacementAdministratorRole() {
        PreAuthorize authorization = PlacementAdminController.class.getAnnotation(PreAuthorize.class);

        assertNotNull(authorization, "Placement admin controller must have a class-level authorization rule");
        assertEquals("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PLACEMENT_ADMIN')", authorization.value());
    }
}
