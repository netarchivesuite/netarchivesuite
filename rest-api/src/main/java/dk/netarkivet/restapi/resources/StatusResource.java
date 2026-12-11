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

import java.lang.management.ManagementFactory;
import java.time.Instant;
import java.util.Map;

import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.annotation.JsonInclude;

import dk.netarkivet.common.Constants;
import dk.netarkivet.restapi.status.HealthCheck;
import dk.netarkivet.restapi.status.HealthCheck.State;
import dk.netarkivet.restapi.status.StatusProvider;

/**
 * Status endpoints for NetarchiveSuite.
 * <ul>
 * <li>{@code GET /api/status}: overall status, health checks and harvest job counts.</li>
 * <li>{@code GET /api/status/health}: health checks only, suitable for monitoring probes.</li>
 * <li>{@code GET /api/status/jobs}: number of harvest jobs per job status.</li>
 * </ul>
 * Responses are 200 OK when the application is UP and 503 Service Unavailable when it is DOWN, so that load balancers
 * and monitoring tools can use the status code alone.
 */
@Path("/status")
@Produces(MediaType.APPLICATION_JSON)
public class StatusResource {

    static final String APPLICATION_NAME = "NetarchiveSuite";

    private static final Logger log = LoggerFactory.getLogger(StatusResource.class);

    private final StatusProvider statusProvider;

    @Inject
    public StatusResource(StatusProvider statusProvider) {
        this.statusProvider = statusProvider;
    }

    @GET
    public Response getStatus() {
        Map<String, HealthCheck> checks = statusProvider.checkHealth();
        State state = overallState(checks);
        Map<String, Integer> jobs = null;
        if (state == State.UP) {
            try {
                jobs = statusProvider.countHarvestJobs();
            } catch (RuntimeException e) {
                log.warn("Could not count harvest jobs", e);
                state = State.DOWN;
            }
        }
        StatusReport report = new StatusReport(APPLICATION_NAME, version(), state, Instant.now().toString(),
                uptimeSeconds(), checks, jobs);
        return withState(state, report);
    }

    @GET
    @Path("/health")
    public Response getHealth() {
        Map<String, HealthCheck> checks = statusProvider.checkHealth();
        State state = overallState(checks);
        return withState(state, new HealthReport(state, checks));
    }

    @GET
    @Path("/jobs")
    public Response getHarvestJobs() {
        try {
            return Response.ok(new JobsReport(statusProvider.countHarvestJobs())).build();
        } catch (RuntimeException e) {
            log.warn("Could not count harvest jobs", e);
            return withState(State.DOWN, new ErrorReport("Harvest job counts are unavailable"));
        }
    }

    static State overallState(Map<String, HealthCheck> checks) {
        for (HealthCheck check : checks.values()) {
            if (check.status() != State.UP) {
                return State.DOWN;
            }
        }
        return State.UP;
    }

    private static Response withState(State state, Object entity) {
        Response.Status httpStatus = state == State.UP ? Response.Status.OK : Response.Status.SERVICE_UNAVAILABLE;
        return Response.status(httpStatus).entity(entity).build();
    }

    private static String version() {
        return Constants.class.getPackage().getSpecificationVersion();
    }

    private static long uptimeSeconds() {
        return ManagementFactory.getRuntimeMXBean().getUptime() / 1000;
    }

    /** Body of {@code GET /api/status}. {@code harvestJobs} is left out when the counts are unavailable. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record StatusReport(String application, String version, State status, String timestamp,
            long uptimeSeconds, Map<String, HealthCheck> checks, Map<String, Integer> harvestJobs) {
    }

    /** Body of {@code GET /api/status/health}. */
    public record HealthReport(State status, Map<String, HealthCheck> checks) {
    }

    /** Body of {@code GET /api/status/jobs}. */
    public record JobsReport(Map<String, Integer> harvestJobs) {
    }

    /** Body returned when a report cannot be produced. */
    public record ErrorReport(String error) {
    }
}
