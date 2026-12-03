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
package dk.netarkivet.archive.bitarchive.distribute;

import dk.netarkivet.common.distribute.Channels;
import dk.netarkivet.common.exceptions.ArgumentNotValid;
import dk.netarkivet.common.exceptions.IOFailure;
import dk.netarkivet.common.utils.FileUtils;
import dk.netarkivet.testutils.ReflectUtils;
import dk.netarkivet.testutils.StringAsserts;
import dk.netarkivet.testutils.TestFileUtils;
import dk.netarkivet.testutils.preconfigured.ReloadSettings;
import dk.netarkivet.testutils.preconfigured.UseTestRemoteFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for GetFileMessage
 */
public class GetFileMessageTester {
    private static final File WORKING = TestInfo.UPLOADMESSAGE_TEMP_DIR;
    UseTestRemoteFile utrf = new UseTestRemoteFile();
    ReloadSettings rs = new ReloadSettings();

    @BeforeEach
    public void setUp() throws IOException {
        rs.setUp();
        utrf.setUp();
        FileUtils.removeRecursively(WORKING);
        TestFileUtils.copyDirectoryNonCVS(TestInfo.UPLOADMESSAGE_ORIGINALS_DIR, WORKING);
    }

    @AfterEach
    public void tearDown() {
        FileUtils.removeRecursively(WORKING);
        utrf.tearDown();
        rs.tearDown();
    }

    @Tag("FailsOnJenkins")
    @Test
    public void testGetData() throws IOException, NoSuchFieldException, IllegalAccessException {
        File origFile = new File(WORKING, "NetarchiveSuite-store1.arc");
        GetFileMessage message = new GetFileMessage(Channels.getAllBa(), Channels.getThisReposClient(),
                origFile.getName(), "ONE");
        message.setFile(origFile);
        File destDir = new File(WORKING, "dest");
        FileUtils.createDir(destDir);
        File destFile = new File(destDir, "NetarchiveSuite-store1.arc");
        message.getData(destFile);
        assertEquals(FileUtils.readFile(origFile),
                FileUtils.readFile(destFile), "File from GetFile should have same content as original");
        Field remoteFileField = ReflectUtils.getPrivateField(GetFileMessage.class, "remoteFile");
        assertNull(remoteFileField.get(message), "Remote file field should have been nulled");
        FileUtils.remove(destFile);
        // Error cases:
        try {
            message.getData(destFile);
            fail("Should not be able to read file a second time");
        } catch (IOFailure e) {
            StringAsserts.assertStringContains("Should mention arcfilename in" + " error message", origFile.getName(),
                    e.getMessage());
        }
        message = new GetFileMessage(Channels.getAllBa(), Channels.getThisReposClient(), origFile.getName(), "KB");
        try {
            message.getData(destFile);
            fail("Should die if no file is set");
        } catch (IOFailure e) {
            StringAsserts.assertStringContains("Should mention arcfilename in" + " error message", origFile.getName(),
                    e.getMessage());
        }
        message.setFile(origFile);
        try {
            message.getData(null);
            fail("Should die on null file");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            message.getData(new File("/fnord"));
            fail("Should die on impossible file");
        } catch (ArgumentNotValid e) {
            StringAsserts.assertStringContains("Should mention file in error", "/fnord", e.getMessage());
        }
        assertFalse(destFile.exists(), "New file should not exist");
        assertTrue(origFile.exists(), "Should not have deleted remote file on error");

        Field remoteFile = ReflectUtils.getPrivateField(GetFileMessage.class, "remoteFile");
        assertNotNull(remoteFile.get(message), "The message should contain a remote file");
        message.clearBuffer();
        assertNull(remoteFile.get(message), "The message should now contain a null instead of the remote file");

    }
}
