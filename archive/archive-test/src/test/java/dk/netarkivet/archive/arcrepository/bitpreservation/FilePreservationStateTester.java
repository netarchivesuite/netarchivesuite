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

import dk.netarkivet.archive.arcrepositoryadmin.ArcRepositoryEntry;
import dk.netarkivet.common.distribute.arcrepository.Replica;
import dk.netarkivet.common.distribute.arcrepository.ReplicaStoreState;
import dk.netarkivet.common.distribute.arcrepository.ReplicaType;
import dk.netarkivet.testutils.ReflectUtils;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class FilePreservationStateTester {

    /**
     * Tests the standard way of using the FilePreservationState.
     *
     * @throws NoSuchMethodException
     * @throws IllegalArgumentException
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    @Test
    public void testState() throws NoSuchMethodException, IllegalArgumentException, IllegalAccessException,
            InvocationTargetException {
        Replica r1 = Replica.getReplicaFromId("ONE");
        Replica r2 = Replica.getReplicaFromId("TWO");
        Replica r3 = Replica.getReplicaFromId("THREE");

        ArcRepositoryEntry are = new ArcRepositoryEntry("filename", "checksum", null);

        Method setState = ReflectUtils.getPrivateMethod(ArcRepositoryEntry.class, "setStoreState", String.class,
                ReplicaStoreState.class);
        setState.invoke(are, r1.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_COMPLETED);
        setState.invoke(are, r2.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_COMPLETED);
        setState.invoke(are, r3.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_FAILED);

        Map<Replica, List<String>> checksumMap = new HashMap<Replica, List<String>>();

        List<String> c1 = new ArrayList<String>();
        c1.add("checksum");
        checksumMap.put(r1, c1);

        List<String> c2 = new ArrayList<String>();
        c2.add("checksum");
        checksumMap.put(r2, c2);

        List<String> c3 = new ArrayList<String>();
        c3.add("muskcehc");
        checksumMap.put(r3, c3);

        // only contains replica 1 and 3.
        FilePreservationState fps = new FilePreservationState("filename", are, checksumMap);

        // check function getBitarchiveChecksum
        assertEquals("[checksum]", fps.getReplicaChecksum(r1).toString(), "Replica ONE should contain 1 checksum value");
        assertEquals("[checksum]", fps.getReplicaChecksum(r2).toString(), "Replica TWO should contain 1 checksum value");
        assertEquals("[muskcehc]", fps.getReplicaChecksum(r3)
                .toString(), "Replica THREE should contain 1 checksum value");

        // check function getAdminDataChecksum
        assertEquals("checksum", fps.getAdminChecksum(), "The admin data should have the common checksum");

        // check function getAdminBitarchiveState
        assertEquals(ReplicaStoreState.UPLOAD_COMPLETED.toString(),
                fps.getAdminReplicaState(r1), "Replica ONE should have UPLOAD_COMPLETED");
        assertEquals(ReplicaStoreState.UPLOAD_COMPLETED.toString(),
                fps.getAdminReplicaState(r2), "Replica TWO should have UPLOAD_COMPLETED");
        assertEquals(ReplicaStoreState.UPLOAD_FAILED.toString(),
                fps.getAdminReplicaState(r3), "Replica THREE should have UPLOAD_FAILED");

        // check function isAdminDataOk
        assertFalse(fps.isAdminDataOk(), "Admin data should not be ok");

        // check function fileIsMissing
        assertFalse(fps.fileIsMissing(r1), "Replica ONE should not be missing the file");
        assertFalse(fps.fileIsMissing(r2), "Replica TWO should not be missing the file");
        assertFalse(fps.fileIsMissing(r3), "Replica THREE should not be missing the file");

        // check function getReferenceBitarchive
        Replica refRep = fps.getReferenceBitarchive();
        assertNotNull(refRep, "A reference replica should be found");
        assertEquals(ReplicaType.BITARCHIVE, refRep.getType(), "The reference replica should be a bitarchive replica");

        // check function getUniqueChecksum
        assertEquals( "checksum", fps.getUniqueChecksum(r1),"Replica ONE should have unique checksum 'checksum'");
        assertEquals( "checksum", fps.getUniqueChecksum(r2),"Replica TWO should have unique checksum 'checksum'");
        assertEquals( "muskcehc", fps.getUniqueChecksum(r3),"Replica THREE should have unique checksum 'muskcehc'");

        // check function getReferenceChecksum
        String refChecksum = fps.getReferenceCheckSum();
        assertEquals( "checksum", refChecksum,"The reference checksum should be 'checksum'");
        assertEquals( refChecksum, fps.getUniqueChecksum(r1),"Replica ONE should have the reference checksum.");
        assertEquals( refChecksum, fps.getUniqueChecksum(r2),"Replica TWO should have the reference checksum.");
        assertNotSame( refChecksum, fps.getUniqueChecksum(r3),"Replica THREE should not have the reference checksum");

        // check function isAdminCheckSumOk
        assertTrue(fps.isAdminCheckSumOk(), "The admin checksum should be ok.");

        // check function getFilename
        assertEquals( "filename", fps.getFilename(),"It should be the file 'filename'");

        // check function toString
        String content = fps.toString();
        assertTrue(content.contains("PreservationStatus for '" + fps.getFilename() + "'"),
                "It should contain the filename");
        assertTrue(content.contains("General store state: "), "It should contain the General store state");
    }

    @Test
    public void testError() throws NoSuchMethodException, IllegalArgumentException, IllegalAccessException,
            InvocationTargetException {
        Replica r1 = Replica.getReplicaFromId("ONE");
        Replica r2 = Replica.getReplicaFromId("TWO");
        Replica r3 = Replica.getReplicaFromId("THREE");

        ArcRepositoryEntry are = new ArcRepositoryEntry("filename", "checksum", null);

        Method setState = ReflectUtils.getPrivateMethod(ArcRepositoryEntry.class, "setStoreState", String.class,
                ReplicaStoreState.class);
        setState.invoke(are, r1.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_FAILED);
        setState.invoke(are, r3.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_COMPLETED);

        Map<Replica, List<String>> checksumMap = new HashMap<Replica, List<String>>();

        List<String> c1 = new ArrayList<String>();
        c1.add("checksum");
        checksumMap.put(r1, c1);

        List<String> c3 = new ArrayList<String>();
        c3.add("muskcehc");
        checksumMap.put(r3, c3);

        // only contains replica 1 and 3.
        FilePreservationState fps = new FilePreservationState("filename", are, checksumMap);

        // getBitarchiveChecksum
        assertEquals(Collections.emptyList(),
                fps.getReplicaChecksum(r2), "Replica TWO should not have any checksums, thus expected empty list.");

        // getAdminBitarchiveState
        assertEquals("No state", fps.getAdminReplicaState(r2), "Replica TWO should not have a state");

        // isAdminDataOk
        assertFalse(fps.isAdminDataOk(), "AdminData should not be ok");

        // getReferenceBitarchive
        assertNull(fps.getReferenceBitarchive(), "No reference bitarchive should be found");

        // getReferenceCheckSum
        assertTrue(fps.getReferenceCheckSum().isEmpty(), "The reference checksum should be emtpy");
    }

    // check isAdminDataOk again!
    @Test
    public void testIsAdminDataOk() throws NoSuchMethodException, IllegalArgumentException, IllegalAccessException,
            InvocationTargetException {
        // scenario 1. empty checksum and admin-state completed.
        Replica r1 = Replica.getReplicaFromId("ONE");
        Replica r2 = Replica.getReplicaFromId("TWO");
        Replica r3 = Replica.getReplicaFromId("THREE");

        ArcRepositoryEntry are = new ArcRepositoryEntry("filename", "checksum", null);

        Method setState = ReflectUtils.getPrivateMethod(ArcRepositoryEntry.class, "setStoreState", String.class,
                ReplicaStoreState.class);
        setState.invoke(are, r1.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_FAILED);
        setState.invoke(are, r3.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_COMPLETED);

        Map<Replica, List<String>> checksumMap = new HashMap<Replica, List<String>>();

        List<String> c1 = new ArrayList<String>();
        checksumMap.put(r1, c1);

        FilePreservationState fps = new FilePreservationState("filename", are, checksumMap);

        assertFalse(fps.isAdminDataOk(), "Scenario 1: empty checksum and admin-state completed");

        // scenario 2. checksum but admin-state not completed.
        are = new ArcRepositoryEntry("filename", "checksum", null);
        setState.invoke(are, r1.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_FAILED);
        checksumMap = new HashMap<Replica, List<String>>();
        c1 = new ArrayList<String>();
        c1.add("checksum");
        checksumMap.put(r1, c1);
        fps = new FilePreservationState("filename", are, checksumMap);

        assertFalse(fps.isAdminDataOk(), "Scenario 2: checksum but admin-state not completed");

        // scenario 3. empty string as admin checksum.
        are = new ArcRepositoryEntry("filename", "", null);
        setState.invoke(are, r1.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_COMPLETED);
        checksumMap = new HashMap<Replica, List<String>>();
        c1 = new ArrayList<String>();
        c1.add("checksum");
        checksumMap.put(r1, c1);
        fps = new FilePreservationState("filename", are, checksumMap);

        assertFalse(fps.isAdminDataOk(), "Scenario 3: empty string as admin checksum");

        // scenario 4. admin data OK
        are = new ArcRepositoryEntry("filename", "checksum", null);
        setState.invoke(are, r1.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_COMPLETED);
        setState.invoke(are, r2.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_COMPLETED);
        setState.invoke(are, r3.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_COMPLETED);
        checksumMap = new HashMap<Replica, List<String>>();
        c1 = new ArrayList<String>();
        c1.add("checksum");
        checksumMap.put(r1, c1);
        List<String> c2 = new ArrayList<String>();
        c2.add("checksum");
        checksumMap.put(r2, c2);
        List<String> c3 = new ArrayList<String>();
        c3.add("checksum");
        checksumMap.put(r3, c3);
        fps = new FilePreservationState("filename", are, checksumMap);

        assertTrue(fps.isAdminDataOk(), "Scenario 4: Admin data OK");

    }

    // check getReferenceBitarchive again!
    @Test
    public void testGetReferenceBitarchive() throws NoSuchMethodException, IllegalArgumentException,
            IllegalAccessException, InvocationTargetException, NoSuchFieldException {
        // scenario 1: no reference checksum.
        Replica r1 = Replica.getReplicaFromId("ONE");
        Replica r2 = Replica.getReplicaFromId("TWO");
        Replica r3 = Replica.getReplicaFromId("THREE");

        ArcRepositoryEntry are = new ArcRepositoryEntry("filename", "checksum", null);

        Method setState = ReflectUtils.getPrivateMethod(ArcRepositoryEntry.class, "setStoreState", String.class,
                ReplicaStoreState.class);
        setState.invoke(are, r1.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_FAILED);
        setState.invoke(are, r3.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_COMPLETED);

        Map<Replica, List<String>> checksumMap = new HashMap<Replica, List<String>>();

        List<String> c1 = new ArrayList<String>();
        checksumMap.put(r1, c1);

        FilePreservationState fps = new FilePreservationState("filename", are, checksumMap);

        assertNull(fps.getReferenceBitarchive(), "Scenario 1: No reference checksum");
        assertEquals("", fps.getReferenceCheckSum(), "Scenario 1: No reference checksum");

        // scenario 2. No bitarchive with reference checksum
        are = new ArcRepositoryEntry("filename", "checksum", null);
        setState.invoke(are, r1.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_FAILED);
        setState.invoke(are, r2.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_COMPLETED);
        setState.invoke(are, r3.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_COMPLETED);

        checksumMap = new HashMap<Replica, List<String>>();
        List<String> c2 = new ArrayList<String>();
        c2.add("checksum");
        checksumMap.put(r2, c2);
        List<String> c3 = new ArrayList<String>();
        c3.add("checksum");
        checksumMap.put(r3, c3);
        fps = new FilePreservationState("filename", are, checksumMap);

        // change the replica type of replica 2 to checksum replica.
        Field repType = ReflectUtils.getPrivateField(Replica.class, "type");
        repType.set(r2, ReplicaType.CHECKSUM);

        assertNull(fps.getReferenceBitarchive(), "Scenario 2: No bitarchive with reference checksum");
        assertEquals("checksum", fps.getReferenceCheckSum(), "Scenario 2: The should be a reference checksum");

        // reinitialize replicas
        Field reps = ReflectUtils.getPrivateField(Replica.class, "knownReplicas");
        reps.set(r1, null);
        Method reinitRep = ReflectUtils.getPrivateMethod(Replica.class, "initializeKnownReplicasList", new Class[]{});
        reinitRep.invoke(r1, new Object[]{});

        assertEquals(Replica.getReplicaFromId("TWO").getType(), ReplicaType.BITARCHIVE);
    }

    // test getUniqueChecksum again!
    @Test
    public void testGetUniqueChecksum() throws NoSuchMethodException, IllegalArgumentException, IllegalAccessException,
            InvocationTargetException {
        // scenario 1: two differen checksums for replica
        Replica r1 = Replica.getReplicaFromId("ONE");

        ArcRepositoryEntry are = new ArcRepositoryEntry("filename", "checksum", null);

        Method setState = ReflectUtils.getPrivateMethod(ArcRepositoryEntry.class, "setStoreState", String.class,
                ReplicaStoreState.class);
        setState.invoke(are, r1.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_COMPLETED);

        Map<Replica, List<String>> checksumMap = new HashMap<Replica, List<String>>();

        List<String> c1 = new ArrayList<String>();
        c1.add("checksum");
        c1.add("muskcehc");
        checksumMap.put(r1, c1);

        FilePreservationState fps = new FilePreservationState("filename", are, checksumMap);

        assertEquals("", fps.getUniqueChecksum(r1), "Scenario 1: two checksums for replica");

        // Scenario 2: no checksum for replica.
        are = new ArcRepositoryEntry("filename", "checksum", null);
        setState.invoke(are, r1.getIdentificationChannel().getName(), ReplicaStoreState.UPLOAD_COMPLETED);
        checksumMap = new HashMap<Replica, List<String>>();
        c1 = new ArrayList<String>();
        checksumMap.put(r1, c1);
        fps = new FilePreservationState("filename", are, checksumMap);

        assertEquals("", fps.getUniqueChecksum(r1), "Scenario 2: no checksum for replica");

    }
}
