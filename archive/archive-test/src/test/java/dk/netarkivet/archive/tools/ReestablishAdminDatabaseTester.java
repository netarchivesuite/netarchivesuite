/*
 * #%L
 * Netarchivesuite - archive - test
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
package dk.netarkivet.archive.tools;

import dk.netarkivet.archive.ArchiveSettings;
import dk.netarkivet.archive.arcrepositoryadmin.ArchiveDBConnection;
import dk.netarkivet.common.utils.Settings;
import dk.netarkivet.testutils.preconfigured.MoveTestFiles;
import dk.netarkivet.testutils.preconfigured.PreserveStdStreams;
import dk.netarkivet.testutils.preconfigured.PreventSystemExit;
import dk.netarkivet.testutils.preconfigured.ReloadSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ReestablishAdminDatabaseTester {
    ReloadSettings rs = new ReloadSettings();
    private PreventSystemExit pse = new PreventSystemExit();
    private PreserveStdStreams pss = new PreserveStdStreams(true);
    private MoveTestFiles mtf = new MoveTestFiles(TestInfo.DATA_DIR, TestInfo.WORKING_DIR);

    @BeforeEach
    public void setUp() {
        ArchiveDBConnection.cleanup();
        rs.setUp();
        mtf.setUp();
        pss.setUp();
        pse.setUp();

        Settings.set(ArchiveSettings.BASEURL_ARCREPOSITORY_ADMIN_DATABASE, TestInfo.DATABASE_URL);
        Settings.set(ArchiveSettings.MACHINE_ARCREPOSITORY_ADMIN_DATABASE, "");
        Settings.set(ArchiveSettings.PORT_ARCREPOSITORY_ADMIN_DATABASE, "");
        Settings.set(ArchiveSettings.DIR_ARCREPOSITORY_ADMIN_DATABASE, "");

    }

    @AfterEach
    public void tearDown() {
        mtf.tearDown();
        pse.tearDown();
        pss.tearDown();
        rs.tearDown();
    }

    @Test
    public void testNonFile() {
        String[] args = new String[]{TestInfo.DATABASE_ADMIN_DATA_FALSE.getPath()};
        try {
            ReestablishAdminDatabase.main(args);
            fail("Should try to System.exit.");
        } catch (SecurityException e) {
            // expected
        }

        int exitCode = pse.getExitValue();
        assertEquals(1, exitCode, "Did not give expected exit code.");
        String errMsg = pss.getErr();
        assertTrue(
                errMsg.contains("The file '" + TestInfo.DATABASE_ADMIN_DATA_FALSE.getAbsolutePath()
                        + "' is not a valid file."),
                "Did not receive correct error message: " + errMsg);
    }

    @Test
    public void testNoReadFile() {
        String[] args = new String[]{TestInfo.DATABASE_ADMIN_DATA_1.getPath()};
        TestInfo.DATABASE_ADMIN_DATA_1.setReadable(false);

        try {
            ReestablishAdminDatabase.main(args);
            fail("Should try to System.exit.");
        } catch (SecurityException e) {
            // expected
        }

        int exitCode = pse.getExitValue();
        assertEquals( 1, exitCode,"Did not give expected exit code.");
        String errMsg = pss.getErr();
        assertTrue(errMsg.contains("Cannot read the file '" + TestInfo.DATABASE_ADMIN_DATA_1.getAbsolutePath() + "'"),
                "Did not receive correct error message: " + errMsg);
    }


}
