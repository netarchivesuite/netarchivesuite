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
package dk.netarkivet.harvester.indexserver.distribute;

import dk.netarkivet.common.distribute.Channels;
import dk.netarkivet.common.distribute.RemoteFile;
import dk.netarkivet.common.distribute.RemoteFileSettings;
import dk.netarkivet.common.distribute.TestRemoteFile;
import dk.netarkivet.common.distribute.indexserver.RequestType;
import dk.netarkivet.common.exceptions.ArgumentNotValid;
import dk.netarkivet.common.exceptions.IllegalState;
import dk.netarkivet.common.exceptions.PermissionDenied;
import dk.netarkivet.common.utils.StringUtils;
import dk.netarkivet.harvester.distribute.HarvesterMessageHandler;
import dk.netarkivet.testutils.Serial;
import dk.netarkivet.testutils.StringAsserts;
import dk.netarkivet.testutils.preconfigured.MoveTestFiles;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for index request message.
 */

public class IndexRequestMessageTester {
    private static final Set<Long> JOB_SET = new HashSet<Long>(Arrays.asList(new Long[]{1L, 2L}));
    private MoveTestFiles mtf = new MoveTestFiles(TestInfo.ORIGINALS_DIR, TestInfo.WORKING_DIR);

    @BeforeEach
    public void setUp() {
        mtf.setUp();
    }

    @AfterEach
    public void tearDown() {
        mtf.tearDown();
    }

    /**
     * Test exceptions in constructor, and default parameters set correctly.
     */
    @Test
    public void testIndexRequestMessage() throws Exception {
        try {
            new IndexRequestMessage((RequestType) null, JOB_SET, null);
            fail("Should throw argument not valid");
        } catch (ArgumentNotValid e) {
            assertTrue(e.getMessage().contains("requestType"), "Should be right exception");
        }
        try {
            new IndexRequestMessage(RequestType.CDX, null, null);
            fail("Should throw argument not valid");
        } catch (ArgumentNotValid e) {
            assertTrue(e.getMessage().contains("jobSet"), "Should be right exception");
        }
        IndexRequestMessage irMsg = new IndexRequestMessage(RequestType.CDX, JOB_SET, null);
        assertEquals(JOB_SET, irMsg.getRequestedJobs(), "Should preserve jobs");
        assertEquals(RequestType.CDX, irMsg.getRequestType(), "Should preserve type");
        assertEquals(Channels.getTheIndexServer(), irMsg.getTo(), "Should be right channel");
        assertEquals(Channels.getThisIndexClient(), irMsg.getReplyTo(), "Should be right channel");
        assertNull(irMsg.getFoundJobs(), "No found jobs yet");
        assertNull(irMsg.getResultFiles(), "No index file found yet");

        Serial.assertTransientFieldsInitialized(irMsg);
    }

    /**
     * Test accept indeed calls the accept accepting indexrequestmessage.
     */
    @Test
    public void testAccept() throws Exception {
        IndexRequestMessage irMsg = new IndexRequestMessage(RequestType.CDX, JOB_SET, null);

        IndexRequestMessageHandler v = new IndexRequestMessageHandler();
        irMsg.accept(v);
        assertTrue(v.b, "Should have called right method");
    }

    /**
     * Test setter/getter.
     */
    @Test
    public void testSetFoundJobs() throws Exception {
        IndexRequestMessage irMsg = new IndexRequestMessage(RequestType.CDX, JOB_SET, null);
        try {
            irMsg.setFoundJobs(null);
            fail("Should throw ArgumentNotValid");
        } catch (ArgumentNotValid e) {
            assertTrue(e.getMessage().contains("foundJobs"), "Should be the right exception");
        }
        assertNull(irMsg.getFoundJobs(), "No found jobs yet");
        irMsg.setFoundJobs(JOB_SET);
        assertEquals(JOB_SET, irMsg.getFoundJobs(), "Should have jobs now.");
    }

    /**
     * Test setter/getter.
     */
    @Test
    public void testSetResultFiles() throws Exception {
        IndexRequestMessage irMsg = new IndexRequestMessage(RequestType.CDX, JOB_SET, null);
        try {
            irMsg.setResultFiles(null);
            fail("Should throw ArgumentNotValid");
        } catch (ArgumentNotValid e) {
            assertTrue(e.getMessage().contains("resultFile"), "Should be the right exception");
        }
        assertNull(irMsg.getResultFiles(), "No index file yet");
        File tempFile = File.createTempFile("temp", "temp", TestInfo.WORKING_DIR);
        File tempFile2 = File.createTempFile("temp", "temp", TestInfo.WORKING_DIR);
        List<RemoteFile> resultFiles = new ArrayList<RemoteFile>(2);
        resultFiles.add(new TestRemoteFile(tempFile, false, false, false));
        resultFiles.add(new TestRemoteFile(tempFile2, false, false, false));
        irMsg.setResultFiles(resultFiles);
        assertEquals(2, irMsg.getResultFiles().size(), "Should have exactly two result files");
        assertEquals(tempFile.getName(), irMsg.getResultFiles().get(0).getName(), "Should have index file .");
        assertEquals(tempFile2.getName(), irMsg.getResultFiles().get(1).getName(), "Should have index file .");
        assertTrue(irMsg.isIndexIsStoredInDirectory(), "Should be multiFile");
        try {
            irMsg.getResultFile();
            fail("Should not allow getting a single file");
        } catch (IllegalState e) {
            StringAsserts.assertStringContains("Should have multi in message", "multiple", e.getMessage());
        }
        try {
            irMsg.setResultFiles(resultFiles);
            fail("Should be impossible to set results files again");
        } catch (IllegalState e) {
            StringAsserts
                    .assertStringContains("Should mention already set", "already has result files", e.getMessage());
        }
    }

    @Test
    public void testSetResultFile() throws IOException {
        IndexRequestMessage irMsg = new IndexRequestMessage(RequestType.CDX, JOB_SET, null);
        try {
            irMsg.setResultFile(null);
            fail("Should throw ArgumentNotValid");
        } catch (ArgumentNotValid e) {
            assertTrue(e.getMessage().contains("resultFile"), "Should be the right exception");
        }
        assertNull(irMsg.getResultFiles(), "No index file yet");
        File tempFile = File.createTempFile("temp", "temp", TestInfo.WORKING_DIR);
        irMsg.setResultFile(new TestRemoteFile(tempFile, false, false, false));
        assertEquals(tempFile.getName(), irMsg.getResultFile().getName(), "Should have index file .");
        assertFalse(irMsg.isIndexIsStoredInDirectory(), "Should be a single-file message");
        try {
            irMsg.getResultFiles();
            fail("Should not allow getting multiple files.");
        } catch (IllegalState e) {
            StringAsserts.assertStringContains("Should mention single file", "single", e.getMessage());
        }
        try {
            irMsg.setResultFile(new TestRemoteFile(tempFile, false, false, false));
            fail("Should be impossible to set results files again");
        } catch (IllegalState e) {
            StringAsserts
                    .assertStringContains("Should mention already set", "already has result files", e.getMessage());
        }
    }

    /**
     * Test NAS-2017. Test that included FTPServer information can be retrieved again.
     */
    @Test
    public void testMessageWithNonNullRemoteFileSettings() {

        RemoteFileSettings ftpSettings = new RemoteFileSettings("localhost", 25, "test", "test123");

        IndexRequestMessage irMsg = new IndexRequestMessage(RequestType.CDX, JOB_SET, ftpSettings);
        RemoteFileSettings ftpSettingsCopy = irMsg.getRemoteFileSettings();

        assertEquals(ftpSettings.getServerName(), ftpSettingsCopy.getServerName());
        assertEquals(ftpSettings.getServerPort(), ftpSettingsCopy.getServerPort());
        assertEquals(ftpSettings.getUserName(), ftpSettingsCopy.getUserName());
        assertEquals(ftpSettings.getUserPassword(), ftpSettingsCopy.getUserPassword());
    }

    /**
     * Test serializability.
     *
     * @throws IOException
     * @throws ClassNotFoundException
     */
    @Test
    public void testSerializability() throws IOException, ClassNotFoundException {
        RemoteFileSettings ftpSettings = new RemoteFileSettings("localhost", 25, "test", "test123");
        IndexRequestMessage irMsg = new IndexRequestMessage(RequestType.CDX, JOB_SET, ftpSettings);
        IndexRequestMessage irMsg2 = Serial.serial(irMsg);
        assertEquals(relevantState(irMsg), relevantState(irMsg2), "Must deserialize to same state");
        irMsg.setNotOk("AARGH");
        irMsg.setFoundJobs(JOB_SET);
        File tempFile = File.createTempFile("temp", "temp");
        tempFile.deleteOnExit();
        List<RemoteFile> resultFiles = new ArrayList<RemoteFile>(1);
        resultFiles.add(new TestRemoteFile(tempFile, false, false, false));
        irMsg.setResultFiles(resultFiles);
        irMsg2 = Serial.serial(irMsg);
        assertEquals(relevantState(irMsg), relevantState(irMsg2), "Must deserialize to same state");
        // Try with non-serializable sets
        irMsg = new IndexRequestMessage(RequestType.CDX, new HashMap<Long, Long>().keySet(), ftpSettings);
        irMsg.setFoundJobs(new HashMap<Long, Long>().keySet());
        irMsg2 = Serial.serial(irMsg);
        assertEquals(relevantState(irMsg), relevantState(irMsg2), "Must deserialize to same state");
    }

    private String relevantState(IndexRequestMessage irMsg) {
        return irMsg.toString() + StringUtils.conjoin(",", irMsg.getRequestedJobs())
                + StringUtils.conjoin(",", irMsg.getFoundJobs()) + irMsg.getRequestType() + irMsg.getResultFiles()
                + irMsg.isIndexIsStoredInDirectory();
    }

    private static class IndexRequestMessageHandler extends HarvesterMessageHandler {

        private boolean b = false;

        public void visit(IndexRequestMessage msg) throws PermissionDenied {
            b = true;
        }
    }

}
