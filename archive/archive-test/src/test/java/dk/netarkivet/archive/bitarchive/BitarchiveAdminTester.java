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
package dk.netarkivet.archive.bitarchive;

import dk.netarkivet.archive.ArchiveSettings;
import dk.netarkivet.common.exceptions.ArgumentNotValid;
import dk.netarkivet.common.exceptions.IOFailure;
import dk.netarkivet.common.exceptions.PermissionDenied;
import dk.netarkivet.common.utils.FileUtils;
import dk.netarkivet.common.utils.Settings;
import dk.netarkivet.testutils.TestFileUtils;
import dk.netarkivet.testutils.preconfigured.ReloadSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * BitArchiveAdminData test class. Unfortunately, in unit tests there is no way I can be sure to have two directories
 * with different amounts of space free, so first dir is always used...
 */

public class BitarchiveAdminTester {
    public static final File DATA_DIR = new File("./tests/dk/netarkivet/archive/bitarchive/data/admindata");
    public static final File WORKING_DIR = new File(DATA_DIR, "working");
    public static final File BA_DIR_1 = new File(WORKING_DIR, "badir1");
    public static final File BA_DIR_2 = new File(WORKING_DIR, "badir2");
    public static final String[] BA_DIR_ALL = {BA_DIR_1.getPath(), BA_DIR_2.getPath()};
    public static final File ORIGINALS_DIR = new File(DATA_DIR, "originals");
    private static final File NOT_BA_DIR = new File(WORKING_DIR, "nobadir");
    private static final String ARC_FILE_NAME = "testfile.arc";
    private static final String TEMPDIR = "tempdir";
    private static final String FILEDIR = "filedir";
    ReloadSettings rs = new ReloadSettings();
    private BitarchiveAdmin ad;

    @BeforeEach
    public void setUp() {
        rs.setUp();
        FileUtils.removeRecursively(WORKING_DIR);
        TestFileUtils.copyDirectoryNonCVS(ORIGINALS_DIR, WORKING_DIR);
        Settings.set(ArchiveSettings.BITARCHIVE_SERVER_FILEDIR, BA_DIR_ALL);
        ad = BitarchiveAdmin.getInstance();
    }

    @AfterEach
    public void tearDown() {
        if (ad != null) {
            ad.close();
        }
        FileUtils.removeRecursively(WORKING_DIR);
        rs.tearDown();
    }

    @Test
    public void testHasEnoughSpace() throws Exception {
        // 1) settings set to 0 bytes required
        Settings.set(ArchiveSettings.BITARCHIVE_MIN_SPACE_LEFT, "1");
        ad.close();
        ad = BitarchiveAdmin.getInstance();
        assertTrue(ad.hasEnoughSpace(), "Should return true");
        // 2) One directory and settings set to return false
        long df = FileUtils.getBytesFree(BA_DIR_1);
        Settings.set(ArchiveSettings.BITARCHIVE_MIN_SPACE_LEFT, Long.toString(2L * df));
        ad.close();
        ad = BitarchiveAdmin.getInstance();
        assertFalse(ad.hasEnoughSpace(), "Should return true");
    }

    @Test
    public void testGetTemporaryPathThrowsException() throws Exception {
        try {
            ad.getTemporaryPath("", 1L);
            fail("should throw argument not valid on invalid filename");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            ad.getTemporaryPath(ARC_FILE_NAME, -1L);
            fail("should throw argument not valid on negative requested size");
        } catch (ArgumentNotValid e) {
            // expected
        }

        long df = FileUtils.getBytesFree(BA_DIR_1);
        try {
            ad.getTemporaryPath(ARC_FILE_NAME, 2L * df);
            fail("should throw iofailure on no space left for file");
        } catch (IOFailure e) {
            // expected
        }

        // Note: This might fail if something is writing heavily to the disk
        // during unit test execution.
        df = FileUtils.getBytesFree(BA_DIR_1);
        try {
            ad.getTemporaryPath(ARC_FILE_NAME, df - Settings.getLong(ArchiveSettings.BITARCHIVE_MIN_SPACE_REQUIRED)
                    + 10000);
            fail("should throw iofailure on no space left for file");
        } catch (IOFailure e) {
            // expected
        }

    }


    @Test
    public void testGetFiles() throws Exception {
        File[] files = ad.getFiles();
        assertEquals(4, files.length, "Should find the four files");
        new File(new File(BA_DIR_1, FILEDIR), "dir").mkdir();
        files = ad.getFiles();
        assertEquals(4, files.length, "Adding a dir should change nothing");
        new File(new File(BA_DIR_1, FILEDIR), "file5").createNewFile();
        ad.updateFileList(BA_DIR_1);
        files = ad.getFiles();
        assertEquals(5, files.length, "Should find new file");
        FileUtils.removeRecursively(BA_DIR_2);
        files = ad.getFiles();
        assertEquals(3, files.length, "Should survive dead dir and still find files");
    }

    @Test
    public void testLookup() throws Exception {
        try {
            ad.lookup(null);
            fail("Should throw exception on null argument");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        BitarchiveARCFile file = ad.lookup("file1");
        assertNotNull(file, "Should find existing file");
        assertEquals("file1", file.getName(), "Should be right file");
        assertEquals(new File(new File(BA_DIR_1, FILEDIR), "file1").getCanonicalPath(), file
                .getFilePath().getCanonicalPath(), "Should be right file");
        file = ad.lookup("file3");
        assertNotNull(file, "Should find existing file");
        assertEquals("file3", file.getName(), "Should be right file");
        assertEquals(new File(new File(BA_DIR_2, FILEDIR), "file3").getCanonicalPath(), file
                .getFilePath().getCanonicalPath(), "Should be right file");
        file = ad.lookup("none");
        assertNull(file, "Should return null on non-existing file");
    }

    @Test
    public void testGetInstance() throws Exception {
        ad.close();
        File baddir = new File(WORKING_DIR, "baddir");
        baddir.createNewFile();
        Settings.set(ArchiveSettings.BITARCHIVE_SERVER_FILEDIR, baddir.getPath());
        try {
            ad = BitarchiveAdmin.getInstance();
            fail("Should throw permission denied on bad dir");
        } catch (PermissionDenied e) {
            // expected
        }

        FileUtils.removeRecursively(baddir);
        baddir.mkdir();
        File tempdir = new File(baddir, TEMPDIR);
        tempdir.createNewFile();
        try {
            ad = BitarchiveAdmin.getInstance();
            fail("Should throw permission denied on bad dir");
        } catch (PermissionDenied e) {
            // expected
        }

        FileUtils.removeRecursively(baddir);
        baddir.mkdir();
        File filedir = new File(baddir, FILEDIR);
        filedir.createNewFile();
        try {
            ad = BitarchiveAdmin.getInstance();
            fail("Should throw permission denied on bad dir");
        } catch (PermissionDenied e) {
            // expected
        }
    }

    @Test
    public void testGetFilesMatching_All() throws Exception {
        // First test that the getFiles() tests work on getFilesMatching w/.*
        File[] files = ad.getFilesMatching(Pattern.compile(".*"));
        assertEquals(4, files.length, "Should find the four files");
        new File(new File(BA_DIR_1, FILEDIR), "dir").mkdir();
        files = ad.getFilesMatching(Pattern.compile(".*"));
        assertEquals(4, files.length, "Adding a dir should change nothing");
        new File(new File(BA_DIR_1, FILEDIR), "file5").createNewFile();
        ad.updateFileList(BA_DIR_1);
        files = ad.getFilesMatching(Pattern.compile(".*"));
        assertEquals(5, files.length, "Should find new file");
        FileUtils.removeRecursively(BA_DIR_2);
        files = ad.getFilesMatching(Pattern.compile(".*"));
        assertEquals(3, files.length, "Should survive dead dir and still find files");
    }

    @Test
    public void testGetFilesMatching_Some() throws Exception {
        // Then test that the regexps are obeyed
        File[] files = ad.getFilesMatching(Pattern.compile("ile."));
        assertEquals(0, files.length, "Should find no files since regexp doesn't match start");
        files = ad.getFilesMatching(Pattern.compile("file[24]"));
        assertEquals(2, files.length, "Should find two files buf found " + Arrays.asList(files));
        List<String> filePaths = new ArrayList<String>();
        for (File f : files) {
            filePaths.add(f.getCanonicalPath());
        }

        String file2path = new File(new File(BA_DIR_1, "filedir"), "file2").getCanonicalPath();
        assertTrue(filePaths.contains(file2path), "Should have " + file2path + " but found " + filePaths);
        String file4path = new File(new File(BA_DIR_2, "filedir"), "file4").getCanonicalPath();
        assertTrue(filePaths.contains(file4path), "Should have " + file4path + " but found " + filePaths);
    }

    @Test
    public void testIsBitarchiveDirectory() throws IOException {
        assertTrue(ad.isBitarchiveDirectory(BA_DIR_1), "Should find existing dir");
        assertTrue(ad.isBitarchiveDirectory(new File(BA_DIR_2, "file3").getCanonicalFile().getParentFile()),
                "Should find existing file's parent dir");
        assertFalse(ad.isBitarchiveDirectory(new File("file1").getCanonicalFile().getParentFile()),
                "Should not find file in wrong dir");
        assertFalse(ad.isBitarchiveDirectory(BA_DIR_1.getCanonicalFile().getParentFile()), "Should not find parent dir");
        try {
            ad.isBitarchiveDirectory(null);
            fail("Should fail on null file");
        } catch (ArgumentNotValid e) {
            // expected
        }
    }

}
