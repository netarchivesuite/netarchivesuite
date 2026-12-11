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

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * The result of a single health check.
 *
 * @param status UP or DOWN
 * @param message a human-readable explanation, only set when there is something to say (typically on DOWN)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record HealthCheck(State status, String message) {

    /** The state of a health check, or of the application as a whole. */
    public enum State {
        UP, DOWN
    }

    public static HealthCheck up() {
        return new HealthCheck(State.UP, null);
    }

    public static HealthCheck down(String message) {
        return new HealthCheck(State.DOWN, message);
    }
}
