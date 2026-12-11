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
package dk.netarkivet.restapi.status;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import dk.netarkivet.harvester.datamodel.HarvestDBConnection;
import dk.netarkivet.harvester.datamodel.JobDAO;
import dk.netarkivet.harvester.datamodel.JobStatus;

/**
 * {@link StatusProvider} backed by the NetarchiveSuite harvest database.
 */
public class NasStatusProvider implements StatusProvider {

    /** Name of the database health check. */
    public static final String DATABASE_CHECK = "database";

    /** Seconds to wait for the database to answer a validity check. */
    private static final int DB_VALIDATION_TIMEOUT_SECONDS = 5;

    private static final Logger log = LoggerFactory.getLogger(NasStatusProvider.class);

    @Override
    public Map<String, HealthCheck> checkHealth() {
        Map<String, HealthCheck> checks = new LinkedHashMap<>();
        checks.put(DATABASE_CHECK, checkDatabase());
        return checks;
    }

    @Override
    public Map<String, Integer> countHarvestJobs() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Map.Entry<JobStatus, Integer> entry : JobDAO.getInstance().getJobStatusCounts().entrySet()) {
            counts.put(entry.getKey().name(), entry.getValue());
        }
        return counts;
    }

    private HealthCheck checkDatabase() {
        Connection c = null;
        try {
            c = HarvestDBConnection.get();
            if (c.isValid(DB_VALIDATION_TIMEOUT_SECONDS)) {
                return HealthCheck.up();
            }
            return HealthCheck.down("Harvest database connection is not valid");
        } catch (SQLException | RuntimeException e) {
            // Do not expose the exception text: it can contain the JDBC URL.
            log.warn("Health check of the harvest database failed", e);
            return HealthCheck.down("Harvest database is unreachable");
        } finally {
            if (c != null) {
                HarvestDBConnection.release(c);
            }
        }
    }
}
