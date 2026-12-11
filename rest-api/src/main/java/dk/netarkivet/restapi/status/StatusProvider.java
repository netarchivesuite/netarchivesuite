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

import java.util.Map;

/**
 * Supplies the information reported by the status endpoints. Kept separate from the JAX-RS resource so that the
 * resource can be tested without a database.
 */
public interface StatusProvider {

    /**
     * Run the health checks.
     *
     * @return the result of each health check, keyed by check name. Never null.
     */
    Map<String, HealthCheck> checkHealth();

    /**
     * Count the harvest jobs in each job status.
     *
     * @return the number of jobs per job status name, including statuses with no jobs.
     * @throws RuntimeException if the counts cannot be read, for example because the database is unreachable.
     */
    Map<String, Integer> countHarvestJobs();
}
