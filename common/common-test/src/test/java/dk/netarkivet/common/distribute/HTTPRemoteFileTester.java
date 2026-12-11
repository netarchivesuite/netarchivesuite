/*
 * #%L
 * Netarchivesuite - common - test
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
package dk.netarkivet.common.distribute;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.File;
import java.io.FileNotFoundException;
import java.net.URL;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dk.netarkivet.common.exceptions.IOFailure;
import dk.netarkivet.common.utils.ChecksumCalculator;
import dk.netarkivet.common.utils.FileUtils;
import dk.netarkivet.testutils.preconfigured.MoveTestFiles;
import dk.netarkivet.testutils.preconfigured.ReloadSettings;
import dk.netarkivet.testutils.preconfigured.UseTestRemoteFile;

/** Tests for HTTPRemoteFile */

@SuppressWarnings({"serial"})
public class HTTPRemoteFileTester {
    MoveTestFiles mtf = new MoveTestFiles(TestInfo.ORIGINALS_DIR, TestInfo.WORKING_DIR);
    UseTestRemoteFile utrf = new UseTestRemoteFile();
    ReloadSettings rs = new ReloadSettings();

    @BeforeEach
    public void setUp() {
        rs.setUp();
        utrf.setUp();
        mtf.setUp();
        // Make sure we're using the right HTTP remote file by closing old
        // registries.
        HTTPSRemoteFileRegistry.getInstance().cleanup();
        HTTPRemoteFileRegistry.getInstance().cleanup();
    }

    @AfterEach
    public void tearDown() {
        HTTPSRemoteFileRegistry.getInstance().cleanup();
        HTTPRemoteFileRegistry.getInstance().cleanup();
        mtf.tearDown();
        utrf.tearDown();
        rs.tearDown();
    }

    @Test
    public void testCopyto() throws Exception {
        // Copying twice with multiple
        HTTPRemoteFile rf = new ForceRemoteHTTPRemoteFile(TestInfo.FILE1, false, false, true);
        File tempFile = File.createTempFile("TEST", "COPYTO", TestInfo.WORKING_DIR);
        rf.copyTo(tempFile);
        String contents = FileUtils.readFile(TestInfo.FILE1);
        assertEquals( contents, FileUtils.readFile(tempFile),"Files should be equal");
        assertTrue(TestInfo.FILE1.exists(), "Original file should still exist when not deletable");

        File tempFile2 = File.createTempFile("TEST", "COPYTO", TestInfo.WORKING_DIR);
        rf.copyTo(tempFile2);
        assertEquals( contents, FileUtils.readFile(tempFile),"Files should be equal, since multiple was true");
        assertTrue(TestInfo.FILE1.exists(), "Original file should still exist when not deletable");

        // Copying twice without multiple
        rf = new ForceRemoteHTTPRemoteFile(TestInfo.FILE1, false, false, false);
        tempFile = File.createTempFile("TEST", "COPYTO", TestInfo.WORKING_DIR);
        rf.copyTo(tempFile);
        assertEquals( contents, FileUtils.readFile(tempFile),"Files should be equal");
        assertTrue(TestInfo.FILE1.exists(), "Original file should still exist when not deletable");

        tempFile2 = File.createTempFile("TEST", "COPYTO", TestInfo.WORKING_DIR);
        try {
            rf.copyTo(tempFile2);
            fail("Multiple copies should not be allowed");
        } catch (IOFailure e) {
            // expected
        }

        // Copying with non-multiple and deletable
        rf = new ForceRemoteHTTPRemoteFile(TestInfo.FILE1, false, true, false);
        tempFile = File.createTempFile("TEST", "COPYTO", TestInfo.WORKING_DIR);
        rf.copyTo(tempFile);
        assertEquals( contents, FileUtils.readFile(tempFile),"Files should be equal");
        assertFalse(TestInfo.FILE1.exists(), "Original file shouldn't exist anymore");
        // recreate the file for next test
        tempFile.renameTo(TestInfo.FILE1);

        // Copying to a file with no parent
        rf = new ForceRemoteHTTPRemoteFile(TestInfo.FILE1, false, true, false);
        tempFile = new File("dummyfile");
        tempFile.deleteOnExit();
        rf.copyTo(tempFile);
        assertEquals( contents, FileUtils.readFile(tempFile),"Files should be equal");
        assertFalse(TestInfo.FILE1.exists(), "Original file shouldn't exist anymore");
        FileUtils.remove(tempFile);
    }

    @Test
    public void testCleanup() throws Exception {
        HTTPRemoteFile rf = new ForceRemoteHTTPRemoteFile(TestInfo.FILE1, false, false, true);
        URL url = rf.url;
        url.openConnection().getInputStream();
        rf.cleanup();
        assertTrue(TestInfo.FILE1.exists(), "File should still exist when not deletable");
        try {
            url.openConnection().getInputStream();
            fail("Should not be available any longer");
        } catch (FileNotFoundException e) {
            // expected
        }

        rf = new ForceRemoteHTTPRemoteFile(TestInfo.FILE1, false, true, true);
        url = rf.url;
        url.openConnection().getInputStream();
        rf.cleanup();
        assertFalse(TestInfo.FILE1.exists(), "File should not exist when deletable");
        try {
            url.openConnection().getInputStream();
            fail("Should not be available any longer");
        } catch (FileNotFoundException e) {
            // expected
        }
        // should not throw exception
        rf.cleanup();
    }

    @Test
    public void testGetChecksum() throws Exception {
        HTTPRemoteFile rf = new ForceRemoteHTTPRemoteFile(TestInfo.FILE1, false, false, true);
        assertEquals( null, rf.getChecksum(),"Should get null (no checksum requested)");
        rf = new ForceRemoteHTTPRemoteFile(TestInfo.FILE1, true, false, true);
        assertEquals(ChecksumCalculator.calculateMd5(TestInfo.FILE1), rf.getChecksum(),"Should get right checksum");
    }

    private class ForceRemoteHTTPRemoteFile extends HTTPRemoteFile {
        public ForceRemoteHTTPRemoteFile(File f, boolean useChecksums, boolean fileDeletable,
                boolean multipleDownloads) {
            super(f, useChecksums, fileDeletable, multipleDownloads);
        }

        protected boolean isLocal() {
            return false;
        }
    }
}
