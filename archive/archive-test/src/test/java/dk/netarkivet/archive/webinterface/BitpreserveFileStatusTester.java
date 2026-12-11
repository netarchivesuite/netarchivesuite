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
package dk.netarkivet.archive.webinterface;

import dk.netarkivet.archive.ArchiveSettings;
import dk.netarkivet.archive.arcrepository.bitpreservation.FileBasedActiveBitPreservation;
import dk.netarkivet.archive.arcrepository.bitpreservation.PreservationState;
import dk.netarkivet.archive.arcrepositoryadmin.AdminData;
import dk.netarkivet.common.distribute.JMSConnectionMockupMQ;
import dk.netarkivet.common.distribute.arcrepository.Replica;
import dk.netarkivet.common.utils.Settings;
import dk.netarkivet.common.utils.StringUtils;
import dk.netarkivet.common.utils.batch.ChecksumJob;
import dk.netarkivet.common.webinterface.WebinterfaceTestCase.TestServletRequest;
import dk.netarkivet.testutils.ReflectUtils;
import dk.netarkivet.testutils.preconfigured.MoveTestFiles;
import dk.netarkivet.testutils.preconfigured.ReloadSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.servlet.jsp.PageContext;
import java.lang.reflect.Field;
import java.sql.Date;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unittest for the class dk.netarkivet.archive.webinterface.BitpreserveFileState.
 */
@SuppressWarnings({"deprecation"})
public class BitpreserveFileStatusTester {
    private static final String GET_INFO_METHOD = "getFilePreservationStatus";
    private static final String ADD_METHOD = "reestablishMissingFile";
    private static final String ADD_COMMAND = dk.netarkivet.archive.webinterface.Constants.ADD_COMMAND;
    private static final String GET_INFO_COMMAND = dk.netarkivet.archive.webinterface.Constants.GET_INFO_COMMAND;
    private static final String BITARCHIVE_NAME_PARAM = dk.netarkivet.archive.webinterface.Constants.BITARCHIVE_NAME_PARAM;

    private static final String FIND_MISSING_FILES = "find-missing-files";
    private static final String FIND_CHECKSUM = "checksum";
    private static final String NUM_MISSING_FILES = "getNumberOfMissingFiles";
    private static final String NUM_FILES = "getNumberOfFiles";
    private static final String DATE_MISSING_FILES = "getDateForMissingFiles";
    private static final String NUM_CHANGED_FILES = "getNumberOfChangedFiles";
    private static final String DATE_CHANGED_FILES = "getDateForChangedFiles";
    private static final String STRING_FILENAME_SEPARATOR = ChecksumJob.STRING_FILENAME_SEPARATOR;

    ReloadSettings rs = new ReloadSettings();
    MoveTestFiles mtf = new MoveTestFiles(TestInfo.ORIGINALS_DIR, TestInfo.WORKING_DIR);

    @BeforeEach
    public void setUp() throws Exception {
        rs.setUp();
        mtf.setUp();
        JMSConnectionMockupMQ.useJMSConnectionMockupMQ();

        Settings.set(ArchiveSettings.DIRS_ARCREPOSITORY_ADMIN, TestInfo.WORKING_DIR.getAbsolutePath());

        if (!Replica.isKnownReplicaId("TWO") || !Replica.isKnownReplicaId("ONE")) {
            List<String> knownIds = new ArrayList<String>();

            fail("These tests assume, that ONE and TWO are known replica ids. Only known replicas are: "
                    + StringUtils.conjoin(", ", knownIds.toArray(Replica.getKnownIds())));
        }
        // super.setUp();
    }

    @AfterEach
    public void tearDown() throws Exception {
        AdminData.getUpdateableInstance().close();
        mtf.tearDown();
        rs.tearDown();
        // super.tearDown();
    }

    @Test
    public void testUtilityClass() {
        ReflectUtils.testUtilityConstructor(BitpreserveFileState.class);
    }


    @Test
    public void testProcessChecksumRequest() throws NoSuchFieldException, IllegalAccessException {
        MockFileBasedActiveBitPreservation mockabp = new MockFileBasedActiveBitPreservation();
        TestServletRequest request = new TestServletRequest();
        Locale l = new Locale("da");
        mockabp.calls.clear();

        // Setup to neither run checksum nor find-missing-files.
        Map<String, String[]> parameters = new HashMap<String, String[]>();
        parameters.put(dk.netarkivet.archive.webinterface.Constants.BITARCHIVE_NAME_PARAM, new String[]{Replica
                .getReplicaFromId("ONE").getName()});
        parameters.put(dk.netarkivet.archive.webinterface.Constants.FILENAME_PARAM, (String[]) null);
        parameters.put(dk.netarkivet.archive.webinterface.Constants.FIX_ADMIN_CHECKSUM_PARAM, (String[]) null);
        parameters.put(dk.netarkivet.archive.webinterface.Constants.CREDENTIALS_PARAM, (String[]) null);
        parameters.put(dk.netarkivet.archive.webinterface.Constants.CHECKSUM_PARAM, (String[]) null);
        request.setParameterMap(parameters);

        StringBuilder res = new StringBuilder();
        PageContext context = dk.netarkivet.common.webinterface.WebinterfaceTestCase.getDummyPageContext(l, request);

        PreservationState ps = BitpreserveFileState.processChecksumRequest(res, context);
        assertNull(ps, "Only null arguments, should give a null result.");

    }

    @Test
    public void testMakeCheckbox() throws NoSuchFieldException, IllegalAccessException {
        String res = BitpreserveFileState.makeCheckbox("TEST-COMMAND", "TEST-ARG1", "TEST-ARG2");

        assertTrue(res.contains("name=\"TEST-COMMAND\""), "Should contain the TEST-COMMAND");
        assertTrue(
                res.contains("value=\"" + "TEST-ARG1"
                        + Constants.STRING_FILENAME_SEPARATOR + "TEST-ARG2" + "\""),
                "Should contain TEST-ARG1 and TEST-ARG2 seperated by "
                        + Constants.STRING_FILENAME_SEPARATOR
                        + " but the result was " + res);
    }


    /**
     * A placeholder for ActiveBitPreservation that's easy to ask questions of.
     */
    // FIXME: MOCK
    class MockFileBasedActiveBitPreservation extends FileBasedActiveBitPreservation {
        public Map<String, List<String>> calls = new HashMap<String, List<String>>();

        public MockFileBasedActiveBitPreservation() throws NoSuchFieldException, IllegalAccessException {
            Field f = ReflectUtils.getPrivateField(FileBasedActiveBitPreservation.class, "instance");
            f.set(null, this);
        }

        public int getCallCount(String methodname) {
            if (calls.containsKey(methodname)) {
                return calls.get(methodname).size();
            } else {
                return 0;
            }
        }

        public void addCall(Map<String, List<String>> map, String key, String args) {
            List<String> oldValue = map.get(key);
            if (oldValue == null) {
                oldValue = new ArrayList<String>();
            }
            oldValue.add(args);
            map.put(key, oldValue);
        }

        public void uploadMissingFiles(Replica replica, String... filename) {
            addCall(calls, ADD_METHOD, filename[0] + "," + replica.getId());
        }

        public PreservationState getPreservationState(String filename) {
            addCall(calls, GET_INFO_METHOD, filename);
            return null;
        }

        public Map<String, PreservationState> getPreservationStateMap(String... filenames) {
            Map<String, PreservationState> result = new HashMap<String, PreservationState>();
            for (String filename : filenames) {
                addCall(calls, GET_INFO_METHOD, filename);
                result.put(filename, null);
            }
            return result;

        }

        public void findMissingFiles(Replica replica) {
            addCall(calls, FIND_MISSING_FILES, replica.getId());
        }

        public void findChangedFiles(Replica replica) {
            addCall(calls, FIND_CHECKSUM, replica.getId());
        }

        public long getNumberOfMissingFiles(Replica replica) {
            addCall(calls, NUM_MISSING_FILES, replica.getType().name());

            return 1L;
        }

        public long getNumberOfFiles(Replica replica) {
            addCall(calls, NUM_FILES, replica.getId());

            return 1L;
        }

        public Date getDateForMissingFiles(Replica replica) {
            addCall(calls, DATE_MISSING_FILES, replica.getId());

            return new Date(0L);
        }

        public long getNumberOfChangedFiles(Replica replica) {
            addCall(calls, NUM_CHANGED_FILES, replica.getId());

            return 1L;
        }

        public Date getDateForChangedFiles(Replica replica) {
            addCall(calls, DATE_CHANGED_FILES, replica.getId());

            return new Date(1L);
        }

        public void cleanup() {
            JMSConnectionMockupMQ.useJMSConnectionMockupMQ();
            super.cleanup();
        }
    }
}
