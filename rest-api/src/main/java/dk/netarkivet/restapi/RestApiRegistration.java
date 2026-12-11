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
package dk.netarkivet.restapi;

import javax.inject.Singleton;

import org.apache.catalina.core.StandardContext;
import org.apache.catalina.startup.Tomcat;
import org.glassfish.hk2.utilities.binding.AbstractBinder;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.servlet.ServletContainer;

import dk.netarkivet.restapi.status.NasStatusProvider;
import dk.netarkivet.restapi.status.StatusProvider;

/**
 * Registers the Jersey servlet serving the REST API under {@code /api/*} in the given Tomcat context.
 */
public final class RestApiRegistration {

    private RestApiRegistration() {
    }

    /**
     * Build the Jersey application: all resources in this package and the services they depend on.
     *
     * @return the Jersey resource configuration
     */
    public static ResourceConfig createResourceConfig() {
        return new ResourceConfig()
                .packages("dk.netarkivet.restapi.resources")
                .register(new AbstractBinder() {
                    @Override
                    protected void configure() {
                        bind(NasStatusProvider.class).to(StatusProvider.class).in(Singleton.class);
                    }
                });
    }

    public static void register(StandardContext context) {
        ServletContainer servlet = new ServletContainer(createResourceConfig());

        Tomcat.addServlet(context, "rest-api", servlet);
        context.addServletMappingDecoded("/api/*", "rest-api");
    }
}
