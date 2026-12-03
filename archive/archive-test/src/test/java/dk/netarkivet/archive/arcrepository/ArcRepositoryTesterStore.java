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
package dk.netarkivet.archive.arcrepository;

import dk.netarkivet.archive.ArchiveSettings;
import dk.netarkivet.common.CommonSettings;
import dk.netarkivet.common.distribute.Channels;
import dk.netarkivet.common.distribute.JMSConnectionMockupMQ;
import dk.netarkivet.common.utils.FileUtils;
import dk.netarkivet.common.utils.Settings;
import dk.netarkivet.testutils.preconfigured.ReloadSettings;
import dk.netarkivet.testutils.preconfigured.UseTestRemoteFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.io.File;
import java.io.IOException;

/**
 * This class tests the store() method of ArcRepository.
 */
@SuppressWarnings({"deprecation", "unchecked"})
public class ArcRepositoryTesterStore {

    /**
     * The directory from where we upload the ARC files.
     */
    private static final File ORIGINALS_DIR = new File(ServerSetUp.TEST_DIR, "originals");
    /**
     * The file that is uploaded during the test.
     */
    private static final File STORABLE_FILE = new File(ORIGINALS_DIR, "NetarchiveSuite-store1.arc");
    private static final File BATCH_RESULT = new File(ORIGINALS_DIR, "checksum");
    private static final File BATCH_RESULT_WRONG = new File(ORIGINALS_DIR, "checksumwrong");
    private static final File BATCH_RESULT_EMPTY = new File(ORIGINALS_DIR, "checksumempty");
    private static final File TEST_DIR = Settings.getFile(CommonSettings.DIR_COMMONTEMPDIR);
    /**
     * The bitarchive directory to work on.
     */
    static final File ARCHIVE_DIR = new File(TEST_DIR, "bitarchive");
    /**
     * The directory used for controller admindata.
     */
    private static final File ADMINDATA_DIR = new File(TEST_DIR, "admindata");
    /**
     * The directory used for storing temporary files.
     */
    private static final File TEMP_DIR = new File(TEST_DIR, "tempdir");
    ReloadSettings rs = new ReloadSettings();
    private UseTestRemoteFile rf = new UseTestRemoteFile();
    private ArcRepository arcRepos;

    public ArcRepositoryTesterStore() {
    }

    @BeforeEach
    public void setUp() throws IOException {
        rs.setUp();
        rf.setUp();
        Settings.set(ArchiveSettings.DIRS_ARCREPOSITORY_ADMIN, ADMINDATA_DIR.getAbsolutePath());
        Settings.set(ArchiveSettings.BITARCHIVE_SERVER_FILEDIR, ARCHIVE_DIR.getAbsolutePath());
        Settings.set(CommonSettings.DIR_COMMONTEMPDIR, TEMP_DIR.getAbsolutePath());

        JMSConnectionMockupMQ.useJMSConnectionMockupMQ();
        JMSConnectionMockupMQ.clearTestQueues();

        Channels.reset();

        FileUtils.removeRecursively(ARCHIVE_DIR);
        FileUtils.removeRecursively(TEMP_DIR);
        FileUtils.removeRecursively(ADMINDATA_DIR);
        FileUtils.createDir(ADMINDATA_DIR);
        FileUtils.createDir(TEMP_DIR);
        Channels.reset();
        // Create a bit archive server that listens to archive events
        arcRepos = ArcRepository.getInstance();
    }

    @AfterEach
    public void tearDown() {
        arcRepos.close();// close down ArcRepository Controller

        FileUtils.removeRecursively(ADMINDATA_DIR);
        FileUtils.removeRecursively(ARCHIVE_DIR);
        FileUtils.removeRecursively(TEMP_DIR);

        JMSConnectionMockupMQ.clearTestQueues();
        rf.tearDown();
        rs.tearDown();
    }


    // TODO: Check that tests are exhaustive, and check more than one BA
}
