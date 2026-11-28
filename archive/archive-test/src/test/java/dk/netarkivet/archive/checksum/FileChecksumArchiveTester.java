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
package dk.netarkivet.archive.checksum;

import dk.netarkivet.archive.ArchiveSettings;
import dk.netarkivet.common.CommonSettings;
import dk.netarkivet.common.utils.FileUtils;
import dk.netarkivet.common.utils.Settings;
import dk.netarkivet.testutils.TestFileUtils;
import dk.netarkivet.testutils.preconfigured.ReloadSettings;
import dk.netarkivet.testutils.preconfigured.UseTestRemoteFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tester class for the FileChecksumArchive.
 */

public class FileChecksumArchiveTester {
    FileChecksumArchive fca;
    ReloadSettings rs = new ReloadSettings();
    UseTestRemoteFile utrf = new UseTestRemoteFile();

    @BeforeEach
    public void setUp() {
        rs.setUp();
        utrf.setUp();

        FileUtils.removeRecursively(TestInfo.WORKING_DIR);
        FileUtils.removeRecursively(TestInfo.TMP_DIR);

        TestFileUtils.copyDirectoryNonCVS(TestInfo.ORIGINAL_DIR, TestInfo.WORKING_DIR);

        Settings.set(ArchiveSettings.CHECKSUM_BASEDIR, TestInfo.CHECKSUM_DIR.getAbsolutePath());
        Settings.set(CommonSettings.USE_REPLICA_ID, "THREE");
        FileChecksumArchive.getInstance().cleanup(); // assure a clean instance
        fca = FileChecksumArchive.getInstance();
    }

    @AfterEach
    public void tearDown() {
        FileUtils.removeRecursively(TestInfo.WORKING_DIR);
        FileUtils.removeRecursively(TestInfo.TMP_DIR);
        rs.tearDown();
        utrf.tearDown();
        fca.cleanup();
    }

    /**
     * Ensure that there is enough space.
     */
    @Test
    public void testChecksum() {
        String checksumFilePath = fca.getFileName();
        assertTrue(new File(checksumFilePath).isFile(), "The checksumFile should exist, but it doesn't");
        assertTrue(fca.hasEnoughSpace(),
                "less than " + Settings.getLong(ArchiveSettings.CHECKSUM_MIN_SPACE_LEFT) + " free on location of checksumfile '" + checksumFilePath + "'");
    }

    /**
     * Checks whether the filename for the checksum file is defined correct in the settings.
     */
    @Test
    public void testFilename() {
        String filename = Settings.get(ArchiveSettings.CHECKSUM_BASEDIR) + "/checksum_THREE.md5";
        assertEquals( fca.getFileName(), filename,"The files should have the same name. ");
    }


    /**
     * Checks how the archive handles it, when there is an admin.data file.
     *
     * @throws IOException
     */
    @Test
    public void testAdminData() throws IOException {
        FileChecksumArchive.getInstance().cleanup();
        // PRINT THE ADMIN FILE
        File adminFile = new File("admin.data");
        adminFile.delete();
        adminFile.createNewFile();
        FileWriter fw = new FileWriter(adminFile);
        // print version
        fw.append("0.4" + "\n");
        // print content.
        fw.append("TEST1.arc checksum1 UPLOAD_STARTED 0" + "\n");
        fw.append("TEST2.arc checksum2 UPLOAD_FAILED 1" + "\n");
        fw.append("TEST3.arc checksum3 UPLOAD_COMPLETED 2" + "\n");
        fw.append("TEST4.arc checksum4 UPLOAD_COMPLETED 3" + "\n");
        fw.append("TEST3.arc checksum3 UPLOAD_COMPLETED 4" + "\n");

        fw.flush();
        fw.close();

        try {
            FileChecksumArchive fca = FileChecksumArchive.getInstance();

            assertFalse(fca.hasEntry("TEST1.arc"), "TEST1.arc is not complete and should not be in archive");
            assertFalse(fca.hasEntry("TEST2.arc"), "TEST2.arc is not complete and should not be in archive");
            assertEquals( "checksum3", fca.getChecksum("TEST3.arc"),"Unexpected checksum for TEST3.arc");
            assertEquals( "checksum4", fca.getChecksum("TEST4.arc"),"Unexpected checksum for TEST4.arc");

            String archiveFile = FileUtils.readFile(fca.getArchiveAsFile());

            Matcher match = Pattern.compile("TEST3.arc").matcher(archiveFile);
            assertTrue(match.find(), "TEST3.arc should be found the first time");
            assertFalse(match.find(match.end()), "TEST3.arc should not be found the second time");
        } finally {
            adminFile.delete();
        }
    }
}
