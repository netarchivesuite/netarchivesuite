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

import dk.netarkivet.archive.arcrepositoryadmin.UpdateableAdminData;
import dk.netarkivet.archive.bitarchive.distribute.BitarchiveClient;
import dk.netarkivet.common.distribute.Channels;
import dk.netarkivet.common.distribute.RemoteFile;
import dk.netarkivet.common.distribute.TestRemoteFile;
import dk.netarkivet.common.distribute.arcrepository.ReplicaStoreState;
import dk.netarkivet.common.exceptions.UnknownID;
import dk.netarkivet.testutils.preconfigured.ReloadSettings;
import dk.netarkivet.testutils.preconfigured.UseTestRemoteFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Unit tests for the ArcRepository class.
 */
@SuppressWarnings({"deprecation", "unchecked"})
public class ArcRepositoryTesterStoreChecksum {

    private static final File TEST_DIR = new File("tests/dk/netarkivet/archive/arcrepository/data/store");
    /**
     * The directory from where we upload the ARC files.
     */
    private static final File ORIGINALS_DIR = new File(TEST_DIR, "originals");
    /**
     * The files that are uploaded during the tests and that must be removed afterwards.
     */
    private static final String[] STORABLE_FILES = new String[]{"NetarchiveSuite-store1.arc",
            "NetarchiveSuite-store2.arc"};
    ArcRepository arcRepos;
    ReloadSettings rs = new ReloadSettings();
    private UseTestRemoteFile rf = new UseTestRemoteFile();

    public ArcRepositoryTesterStoreChecksum() {
    }

    @BeforeEach
    public void setUp() {
        rs.setUp();
        Channels.reset();
        ServerSetUp.setUp();
        arcRepos = ServerSetUp.getArcRepository();
        rf.setUp();
    }

    @AfterEach
    public void tearDown() {
        rf.tearDown();
        ServerSetUp.tearDown();
        rs.tearDown();
    }


    /**
     * Tests that Controller.getCheckSum() behaves as expected when using a reference to a non-stored file.
     */
    @Test
    public void testGetChecksumNotStoredFile() {
        File file = new File(ORIGINALS_DIR, STORABLE_FILES[0]);
        // do nothing with file - e.g. not storing it
        // thus checksum reference table should not contain an entry for
        // the file, i.e. getCheckSum() should return null:
        try {
            UpdateableAdminData.getUpdateableInstance().getCheckSum(file.getName());
            fail("Should throw UnknownID when getting non-existing checksum");
        } catch (UnknownID e) {
            // Expected
        }
    }

    /**
     * Check what happens if we're being sent a checksum while uploading. Test for bug #410.
     */
    @Test
    public void testStoreChecksumWhileUploading() throws NoSuchMethodException, IllegalAccessException,
            InvocationTargetException, NoSuchFieldException {

        final String correctChecksum = "correct checksum";
        final String ba1Name = "ba1";
        final String ba2Name = "ba2";

        UpdateableAdminData ad = UpdateableAdminData.getUpdateableInstance();

        String arcFileName = "store1a.ARC";
        // ArchiveStoreState generalState
        // = new ArchiveStoreState(BitArchiveStoreState.UPLOAD_STARTED);
        ad.addEntry(arcFileName, null, correctChecksum);
        ad.setState(arcFileName, ba1Name, ReplicaStoreState.UPLOAD_STARTED);
        ad.setState(arcFileName, ba2Name, ReplicaStoreState.DATA_UPLOADED);

        Method m = ArcRepository.class.getDeclaredMethod("processCheckSum", new Class[]{String.class, String.class,
                String.class, String.class, boolean.class});
        m.setAccessible(true);
        m.invoke(arcRepos, new Object[]{arcFileName, ba1Name, correctChecksum, correctChecksum, true});
        assertEquals(ReplicaStoreState.UPLOAD_COMPLETED,
                ad.getState(arcFileName, ba1Name), "Should be in state STORE_COMPLETED after correct checksum");

        arcFileName = "store1b.ARC";

        ad.addEntry(arcFileName, null, correctChecksum);
        ad.setState(arcFileName, ba1Name, ReplicaStoreState.UPLOAD_STARTED);
        ad.setState(arcFileName, ba2Name, ReplicaStoreState.DATA_UPLOADED);
        m.invoke(arcRepos, new Object[]{arcFileName, ba1Name, correctChecksum, "wrong checksum", true});
        assertEquals(ReplicaStoreState.UPLOAD_FAILED,
                ad.getState(arcFileName, ba1Name), "Should go into UPLOAD_FAILED without outstanding remotefile");

        arcFileName = "NetarchiveSuite-store2.arc";
        ad.addEntry(arcFileName, null, correctChecksum);
        ad.setState(arcFileName, ba1Name, ReplicaStoreState.UPLOAD_STARTED);
        ad.setState(arcFileName, ba2Name, ReplicaStoreState.DATA_UPLOADED);
        Field f = ArcRepository.class.getDeclaredField("outstandingRemoteFiles");
        f.setAccessible(true);
        Map<String, RemoteFile> outstandingRemoteFiles = (Map<String, RemoteFile>) f.get(arcRepos);
        f = ArcRepository.class.getDeclaredField("connectedReplicas");
        f.setAccessible(true);
        Map<String, BitarchiveClient> connectedBitarchives = (Map<String, BitarchiveClient>) f.get(arcRepos);
        connectedBitarchives.put(ba1Name,
                BitarchiveClient.getInstance(Channels.getAllBa(), Channels.getAnyBa(), Channels.getTheBamon()));
        // Have to use a real file here, as startUpload will grab the name
        outstandingRemoteFiles.put(arcFileName, new TestRemoteFile(new File(ORIGINALS_DIR, STORABLE_FILES[1]), false,
                false, false));
        m.invoke(arcRepos, new Object[]{arcFileName, ba1Name, correctChecksum, "wrong checksum", true});
        assertEquals(ReplicaStoreState.UPLOAD_FAILED,
                ad.getState(STORABLE_FILES[1], ba1Name), "Wrong checksum should always result in upload failure");
    }
}
