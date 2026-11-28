/*
 * #%L
 * Netarchivesuite - harvester - test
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
package dk.netarkivet.harvester.datamodel;

import dk.netarkivet.common.CommonSettings;
import dk.netarkivet.common.utils.Settings;
import dk.netarkivet.testutils.preconfigured.ReloadSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class MySQLSpecificsTester {
    ReloadSettings rs = new ReloadSettings();

    @BeforeEach
    public void setUp() throws Exception {
        rs.setUp();
        Settings.set(CommonSettings.DB_SPECIFICS_CLASS, "dk.netarkivet.harvester.datamodel.MySQLSpecifics");
    }

    @AfterEach
    public void tearDown() throws Exception {
        rs.tearDown();
    }

    @Test
    public void testLoadClass() {
        DBSpecifics instance = DBSpecifics.getInstance(CommonSettings.DB_SPECIFICS_CLASS);
        assertNotNull(instance, "instance should not be null");
    }

    @Test
    public void testGetDriverClassName() {
        DBSpecifics instance = DBSpecifics.getInstance(CommonSettings.DB_SPECIFICS_CLASS);
        assertEquals(instance.getDriverClassName(), "com.mysql.jdbc.Driver", "Wrong driver");
    }
}
