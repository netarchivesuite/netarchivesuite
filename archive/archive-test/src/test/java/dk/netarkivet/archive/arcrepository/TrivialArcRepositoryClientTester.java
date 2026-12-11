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

import dk.netarkivet.common.CommonSettings;
import dk.netarkivet.common.arcrepository.TrivialArcRepositoryClient;
import dk.netarkivet.common.distribute.arcrepository.ArcRepositoryClient;
import dk.netarkivet.common.distribute.arcrepository.BatchStatus;
import dk.netarkivet.common.distribute.arcrepository.Replica;
import dk.netarkivet.common.utils.ChecksumCalculator;
import dk.netarkivet.common.utils.FileUtils;
import dk.netarkivet.common.utils.Settings;
import dk.netarkivet.common.utils.batch.FileListJob;
import dk.netarkivet.testutils.preconfigured.MoveTestFiles;
import dk.netarkivet.testutils.preconfigured.ReloadSettings;
import dk.netarkivet.testutils.preconfigured.UseTestRemoteFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Unit-tests for the class TrivialArcRepositoryClient
 */
public class TrivialArcRepositoryClientTester {
    MoveTestFiles mtf = new MoveTestFiles(
            TestInfo.DISTRIBUTE_ARCREPOSITORY_ORIGINALS_DIR,
            TestInfo.DISTRIBUTE_ARCREPOSITORY_WORKING_DIR);
    ReloadSettings rs = new ReloadSettings();
    UseTestRemoteFile utrf = new UseTestRemoteFile();

    @BeforeEach
    public void setUp() {
        rs.setUp();
        utrf.setUp();

        Settings.set(CommonSettings.DIR_COMMONTEMPDIR,
                TestInfo.DISTRIBUTE_ARCREPOSITORY_WORKING_DIR.getAbsolutePath());
        mtf.setUp();
    }

    @AfterEach
    public void tearDown() {
        mtf.tearDown();
        utrf.tearDown();
        rs.tearDown();
    }

    @Test
    public void testStore() throws Exception {
        ArcRepositoryClient arcrep = new TrivialArcRepositoryClient();

        BatchStatus status = arcrep.batch(new FileListJob(), "BA");
        assertEquals(0, status.getNoOfFilesProcessed(), "Should have no files processed at outset");

        FileUtils.copyFile(TestInfo.DISTRIBUTE_ARCREPOSITORY_SAMPLE_FILE,
                TestInfo.DISTRIBUTE_ARCREPOSITORY_SAMPLE_FILE_COPY);
        arcrep.store(TestInfo.DISTRIBUTE_ARCREPOSITORY_SAMPLE_FILE);
        assertFalse(TestInfo.DISTRIBUTE_ARCREPOSITORY_SAMPLE_FILE.exists(), "Should have deleted file after upload");
        status = arcrep.batch(new FileListJob(), "BA");
        assertEquals(1, status.getNoOfFilesProcessed(), "Should have 1 files processed after store");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        status.getResultFile().appendTo(out);
        assertEquals(
                TestInfo.DISTRIBUTE_ARCREPOSITORY_SAMPLE_FILE.getName() + "\n", out.toString(), "Should list the one file");
        File f = File.createTempFile("foo", "bar", FileUtils.getTempDir());
        arcrep.getFile(TestInfo.DISTRIBUTE_ARCREPOSITORY_SAMPLE_FILE.getName(),
                Replica.getReplicaFromId("TWO"), f);
        assertEquals(
                ChecksumCalculator
                        .calculateMd5(TestInfo.DISTRIBUTE_ARCREPOSITORY_SAMPLE_FILE_COPY),
                ChecksumCalculator.calculateMd5(f), "Should have expected contents back");
    }
}
