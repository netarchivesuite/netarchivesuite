/*
 * #%L
 * Netarchivesuite - REST API
 * %%
 * Copyright (C) 2005 - 2018 The Royal Danish Library,
 *             the National Library of France and the Austrian National Library.
 * %%
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation, either version 2.1 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Lesser Public License for more details.
 *
 * You should have received a copy of the GNU General Lesser Public
 * License along with this program.  If not, see
 * <http://www.gnu.org/licenses/lgpl-2.1.html>.
 * #L%
 */
package dk.netarkivet.restapi.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;

import javax.ws.rs.core.Application;
import javax.ws.rs.core.Response;

import org.glassfish.hk2.utilities.binding.AbstractBinder;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.test.JerseyTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dk.netarkivet.restapi.status.HealthCheck;
import dk.netarkivet.restapi.status.StatusProvider;

/**
 * Exercises the status endpoints over Jersey's in-memory container, with a fake {@link StatusProvider} instead of
 * the harvest database.
 */
public class StatusResourceTest {

    private FakeStatusProvider provider;
    private JerseyTest jersey;

    @BeforeEach
    public void setUp() throws Exception {
        provider = new FakeStatusProvider();
        jersey = new JerseyTest() {
            @Override
            protected Application configure() {
                return new ResourceConfig(StatusResource.class).register(new AbstractBinder() {
                    @Override
                    protected void configure() {
                        bind(provider).to(StatusProvider.class);
                    }
                });
            }
        };
        jersey.setUp();
    }

    @AfterEach
    public void tearDown() throws Exception {
        jersey.tearDown();
    }

    @Test
    public void statusIsUpWithJobCountsWhenHealthy() {
        Response response = jersey.target("status").request().get();
        assertEquals(200, response.getStatus());
        String body = response.readEntity(String.class);
        assertTrue(body.contains("\"application\":\"NetarchiveSuite\""), body);
        assertTrue(body.contains("\"status\":\"UP\""), body);
        assertTrue(body.contains("\"database\":{\"status\":\"UP\"}"), body);
        assertTrue(body.contains("\"harvestJobs\":{\"NEW\":2,\"STARTED\":1}"), body);
    }

    @Test
    public void statusIsDownWithoutJobCountsWhenUnhealthy() {
        provider.databaseUp = false;
        Response response = jersey.target("status").request().get();
        assertEquals(503, response.getStatus());
        String body = response.readEntity(String.class);
        assertTrue(body.contains("\"status\":\"DOWN\""), body);
        assertTrue(body.contains("\"message\":\"Harvest database is unreachable\""), body);
        assertFalse(body.contains("harvestJobs"), body);
    }

    @Test
    public void statusIsDownWhenJobCountsFail() {
        provider.jobCountsFail = true;
        Response response = jersey.target("status").request().get();
        assertEquals(503, response.getStatus());
        String body = response.readEntity(String.class);
        assertTrue(body.contains("\"status\":\"DOWN\""), body);
        assertFalse(body.contains("harvestJobs"), body);
    }

    @Test
    public void healthReportsChecksOnly() {
        Response response = jersey.target("status/health").request().get();
        assertEquals(200, response.getStatus());
        assertEquals("{\"status\":\"UP\",\"checks\":{\"database\":{\"status\":\"UP\"}}}",
                response.readEntity(String.class));

        provider.databaseUp = false;
        response = jersey.target("status/health").request().get();
        assertEquals(503, response.getStatus());
    }

    @Test
    public void jobsReportsCountsPerStatus() {
        Response response = jersey.target("status/jobs").request().get();
        assertEquals(200, response.getStatus());
        assertEquals("{\"harvestJobs\":{\"NEW\":2,\"STARTED\":1}}", response.readEntity(String.class));
    }

    @Test
    public void jobsIsUnavailableWhenCountsFail() {
        provider.jobCountsFail = true;
        Response response = jersey.target("status/jobs").request().get();
        assertEquals(503, response.getStatus());
        assertEquals("{\"error\":\"Harvest job counts are unavailable\"}", response.readEntity(String.class));
    }

    private static class FakeStatusProvider implements StatusProvider {
        volatile boolean databaseUp = true;
        volatile boolean jobCountsFail = false;

        @Override
        public Map<String, HealthCheck> checkHealth() {
            Map<String, HealthCheck> checks = new LinkedHashMap<>();
            checks.put("database", databaseUp ? HealthCheck.up() : HealthCheck.down("Harvest database is unreachable"));
            return checks;
        }

        @Override
        public Map<String, Integer> countHarvestJobs() {
            if (jobCountsFail) {
                throw new IllegalStateException("database gone");
            }
            Map<String, Integer> counts = new LinkedHashMap<>();
            counts.put("NEW", 2);
            counts.put("STARTED", 1);
            return counts;
        }
    }
}
