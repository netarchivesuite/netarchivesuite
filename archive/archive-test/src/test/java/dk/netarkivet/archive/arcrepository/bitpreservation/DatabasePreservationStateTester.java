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

package dk.netarkivet.archive.arcrepository.bitpreservation;

import dk.netarkivet.archive.arcrepositoryadmin.ChecksumStatus;
import dk.netarkivet.archive.arcrepositoryadmin.FileListStatus;
import dk.netarkivet.archive.arcrepositoryadmin.ReplicaFileInfo;
import dk.netarkivet.common.distribute.arcrepository.Replica;
import dk.netarkivet.common.distribute.arcrepository.ReplicaStoreState;
import dk.netarkivet.common.distribute.arcrepository.ReplicaType;
import dk.netarkivet.common.exceptions.IllegalState;
import org.junit.jupiter.api.Test;

import java.sql.Date;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class DatabasePreservationStateTester {

    @Test
    public void testState() {

        Replica r1 = Replica.getReplicaFromId("ONE");
        Replica r2 = Replica.getReplicaFromId("TWO");
        Replica r3 = Replica.getReplicaFromId("THREE");

        long guid = 0L;
        long fileId = 1L;
        long segmentId = 0L;
        String cs = "checksum";
        Date now = new Date(Calendar.getInstance().getTimeInMillis());

        List<ReplicaFileInfo> rfis = new ArrayList<ReplicaFileInfo>();
        rfis.add(new ReplicaFileInfo(guid, "ONE", fileId, segmentId, cs, ReplicaStoreState.UPLOAD_COMPLETED.ordinal(),
                FileListStatus.OK.ordinal(), ChecksumStatus.OK.ordinal(), now, now));
        rfis.add(new ReplicaFileInfo(guid, "TWO", fileId, segmentId, cs, ReplicaStoreState.UPLOAD_COMPLETED.ordinal(),
                FileListStatus.OK.ordinal(), ChecksumStatus.OK.ordinal(), now, now));
        rfis.add(new ReplicaFileInfo(guid, "THREE", fileId, segmentId, "muskcehc", ReplicaStoreState.UPLOAD_FAILED
                .ordinal(), FileListStatus.MISSING.ordinal(), ChecksumStatus.CORRUPT.ordinal(), now, now));

        DatabasePreservationState dps = new DatabasePreservationState("filename", rfis);

        // check function getBitarchiveChecksum
        assertEquals("checksum", dps.getReplicaChecksum(r1).get(0), "The checksum for replica ONE should be 'checksum'");
        assertEquals("checksum", dps.getReplicaChecksum(r2).get(0), "The checksum for replica TWO should be 'checksum'");
        assertEquals(0, dps.getReplicaChecksum(r3).size(), "Replica THREE is missing the file, and thus no checksum");

        // check function getAdminChecksum
        assertEquals("NO ADMIN CHECKSUM!",
                dps.getAdminChecksum(), "No admin data for database preservation state, thus no checksum");

        // check function getAdminBitarchiveState
        assertEquals(ReplicaStoreState.UPLOAD_COMPLETED.toString(),
                dps.getAdminReplicaState(r1), "Replica ONE should have state UPLOAD_COMPLETE");
        assertEquals(ReplicaStoreState.UPLOAD_COMPLETED.toString(),
                dps.getAdminReplicaState(r2), "Replica TWO should have state UPLOAD_COMPLETE");
        assertEquals(ReplicaStoreState.UPLOAD_FAILED.toString(),
                dps.getAdminReplicaState(r3), "Replica THREE should have state UPLOAD_FAILED");

        // check function isAdminDataOk
        assertTrue(dps.isAdminDataOk(), "The admin data should be ok, since it does not exist.");

        // check function getReferenceBitarchive
        Replica refRep = dps.getReferenceBitarchive();
        assertNotNull(refRep, "The reference replica should not be null");
        assertEquals(ReplicaType.BITARCHIVE, refRep.getType(), "The reference replica should be a bitarchive");

        // check function getUniqueChecksum
        assertEquals("checksum", dps.getUniqueChecksum(r1), "The checksum for replica ONE should be 'checksum'");
        assertEquals("checksum", dps.getUniqueChecksum(r2), "The checksum for replica TWO should be 'checksum'");
        assertTrue(dps.getUniqueChecksum(r3).isEmpty(), "Replica THREE is missing the file, and thus empty checksum");

        // check function fileIsMissing
        assertFalse(dps.fileIsMissing(r1), "Replica ONE should not be missing the file");
        assertTrue(dps.fileIsMissing(r3), "Replica THREE should be missing the file");

        // check function getReferenceChecksum
        String refChecksum = dps.getReferenceCheckSum();
        assertEquals("checksum", refChecksum, "The reference checksum should be 'checksum'");
        assertEquals(refChecksum, dps.getUniqueChecksum(r1), "Replica ONE should have the reference checksum.");
        assertEquals(refChecksum, dps.getUniqueChecksum(r2), "Replica TWO should have the reference checksum.");
        assertNotSame(refChecksum, dps.getUniqueChecksum(r3), "Replica THREE should not have the reference checksum");

        // check function isAdminChecksumOk
        assertTrue(dps.isAdminCheckSumOk(), "The admin data should be OK");

        // check function getFilename
        String filename = dps.getFilename();
        assertEquals("filename", filename, "The filename should be 'filename'");

        // check function toString
        String content = dps.toString();
        assertTrue(content.contains(filename), "Should have the filename");
        assertTrue(content.contains(r1.getId()), "Should have the id of replica ONE");
        assertTrue(content.contains(r2.getId()), "Should have the id of replica TWO");
        assertTrue(content.contains(r3.getId()), "Should have the id of replica THREE");

    }

    @Test
    public void testError() {
        long guid = 0L;
        long fileId = 1L;
        long segmentId = 0L;
        String cs = "checksum";
        Date now = new Date(Calendar.getInstance().getTimeInMillis());

        List<ReplicaFileInfo> rfis = new ArrayList<ReplicaFileInfo>();
        rfis.add(new ReplicaFileInfo(guid, "ONE", fileId, segmentId, cs, ReplicaStoreState.UPLOAD_FAILED.ordinal(),
                FileListStatus.MISSING.ordinal(), ChecksumStatus.CORRUPT.ordinal(), now, now));
        rfis.add(new ReplicaFileInfo(guid, "TWO", fileId, segmentId, "wrongChecksum", ReplicaStoreState.UPLOAD_FAILED
                .ordinal(), FileListStatus.MISSING.ordinal(), ChecksumStatus.CORRUPT.ordinal(), now, now));
        rfis.add(new ReplicaFileInfo(guid, "THREE", fileId, segmentId, "muskcehc", ReplicaStoreState.UPLOAD_COMPLETED
                .ordinal(), FileListStatus.OK.ordinal(), ChecksumStatus.OK.ordinal(), now, now));

        DatabasePreservationState dps = new DatabasePreservationState("filename", rfis);

        // test error in getReferenceBitarchive
        assertNull(dps.getReferenceBitarchive(), "Only checksum replica is ok, thus not reference bitarchive.");

        // getReferenceChecksum
        try {
            dps.getReferenceCheckSum();
            fail("No reference checksum should be found.");
        } catch (IllegalState e) {
            // expected.
        }
    }
}
