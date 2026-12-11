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

package dk.netarkivet.common.utils;

import dk.netarkivet.common.CommonSettings;
import dk.netarkivet.common.distribute.RemoteFile;
import dk.netarkivet.common.distribute.RemoteFileFactory;
import dk.netarkivet.common.distribute.TestRemoteFile;
import dk.netarkivet.common.exceptions.ArgumentNotValid;
import dk.netarkivet.common.exceptions.IOFailure;
import dk.netarkivet.testutils.CollectionAsserts;
import dk.netarkivet.testutils.FileAsserts;
import dk.netarkivet.testutils.StringAsserts;
import dk.netarkivet.testutils.TestFileUtils;
import dk.netarkivet.testutils.preconfigured.ReloadSettings;
import dk.netarkivet.testutils.preconfigured.UseTestRemoteFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the FileUtils class.
 */
public class FileUtilsTester {
    private static final File BASE_DIR = new File("tests/dk/netarkivet/common/utils");
    private static final File ORIGINALS = new File(BASE_DIR, "fileutils_data");
    private static final File WORKING = new File(BASE_DIR, "working");
    private static final File NO_SUCH_FILE = new File(WORKING, "no_file");
    private static final File SUBDIR = new File(WORKING, "subdir");
    private static final File EMPTY = new File(WORKING, "emptyfile.txt");
    private static final File SMALL_FILE = new File(WORKING, "smallfile.txt");
    private static final File RATHER_BIG_FILE = new File(WORKING, "rather_bigfile.txt");
    private static final File SMALL_COMPRESSED_INDEX_DIR = new File(WORKING, "smallindex");
    ReloadSettings rs = new ReloadSettings();
    private UseTestRemoteFile rf = new UseTestRemoteFile();

    @BeforeEach
    public void setUp() {
        // FIXME: Find proper way to be locale neutral in this test
        Locale.setDefault(Locale.US);
        //
        rs.setUp();
        FileUtils.removeRecursively(WORKING);
        TestFileUtils.copyDirectoryNonCVS(ORIGINALS, WORKING);
        rf.setUp();
    }

    @AfterEach
    public void tearDown() {
        FileUtils.removeRecursively(WORKING);
        rf.tearDown();
        rs.tearDown();
    }

    /**
     * Tests removeRecusively method
     */
    @Test
    public void testRemoveRecursively() {
        assertFalse(FileUtils.removeRecursively(NO_SUCH_FILE), "Should return false when removing non-existent file: ");
        assertTrue(FileUtils.removeRecursively(SUBDIR),
                "Should return true when removing actually existing " + "directory: ");
        assertFalse(SUBDIR.isDirectory(), "Have not removed subdirectory");
    }

    /**
     * Check that recursive file filter works correctly
     */
    @Test
    public void testGetFilesRecursively() {
        List<File> l = FileUtils.getFilesRecursively(WORKING.getAbsolutePath(), new ArrayList<File>(), ".arc");
        assertEquals(4, l.size(), "Wrong number of files returned");
    }

    /**
     * test that FileUtils.append can append between two remote files.
     */
    @Test
    public void testAppendRemoteFiles() throws IOException {
        Settings.set(CommonSettings.REMOTE_FILE_CLASS, TestRemoteFile.class.getName());
        File in_1 = new File(WORKING, "append_data/file1");
        File in_2 = new File(WORKING, "append_data/file2");
        File out_file = new File(WORKING, "append_data/output");
        RemoteFile rf1 = RemoteFileFactory.getInstance(in_1, true, false, true);
        RemoteFile rf2 = RemoteFileFactory.getInstance(in_2, true, false, true);
        OutputStream out = new FileOutputStream(out_file);
        // Test null arguments
        try {
            rf1.appendTo(null);
            fail("Should throw ArgumentNotValid");
        } catch (ArgumentNotValid e) {
            // expected
        }
        // Now do the actual test
        rf1.appendTo(out);
        rf2.appendTo(out);
        out.close();
        FileAsserts.assertFileNumberOfLines("File has wrong number of lines", out_file, 2);
        FileAsserts.assertFileContains("Missing content", "1", out_file);
        FileAsserts.assertFileContains("Missing content", "2", out_file);
    }

    /**
     * Check that we can at least get some information out of getBytesFree
     */
    @Test
    public void testGetBytesFree() throws Exception {
        long free1 = FileUtils.getBytesFree(NO_SUCH_FILE);
        assertEquals(0, free1, "Should report 0 on non-existing file");
        long free2 = FileUtils.getBytesFree(EMPTY);
        assertTrue(free2 > 0, "Should get a value on a file");
        long free3 = FileUtils.getBytesFree(WORKING);
        assertTrue(free3 > 0, "Should get a value on a directory");
        long free4 = FileUtils.getBytesFree(new File("/does/not/exist"));
        assertEquals(0, free4, "Should report 0 on non-existing dir");
    }

    @Test
    public void testCreateDir() throws InterruptedException {
        // FIXME NAS-2319
        /*
         * try { FileUtils.createDir(new File("/foo")); fail("Should fail when given a nonwritable path"); } catch
         * (PermissionDenied e) { // Expected }
         */
        try {
            FileUtils.createDir(new File(""));
            fail("Should fail when given no dirs");
        } catch (ArgumentNotValid e) {
            // Expected
        }
        File newdir = new File(WORKING, "newdir");
        FileUtils.createDir(newdir);
        assertTrue(newdir.isDirectory() && newdir.canWrite(), "Directory should be created and writable");

        File newdir2 = new File(new File(WORKING, "newdir2"), "subdir");
        FileUtils.createDir(newdir2);
        assertTrue(newdir2.isDirectory() && newdir2.canWrite(), "Directory with parent should be created and writable");

    }

    @Test
    // FIXME: Rewrite threads to callables.
    public void testCreateDirInParallel() throws InterruptedException {
        // Test that multiple threads making a directory at once don't fail
        List<Thread> threads = new ArrayList<Thread>();
        final boolean[] failed = new boolean[]{false};
        final File threaddir = new File(WORKING, "threaddir/dir1/dir2");
        for (int i = 0; i < 10; i++) {
            threads.clear();
            boolean deleted = threaddir.delete();
            if (!deleted) {
                System.out.println("a File could not be deleted");
            }
            for (int j = 0; j < 10; j++) {
                threads.add(new Thread() {
                    public void run() {
                        try {
                            ApplicationUtils.dirMustExist(threaddir);
                        } catch (Exception e) {
                            System.out.println("Exception " + e);
                            e.printStackTrace();
                            failed[0] = true;
                        }
                    }
                });
            }
            for (Thread t : threads) {
                t.start();
            }
            WAITLOOP:
            do {
                Thread.sleep(10);
                for (Thread t : threads) {
                    if (t.isAlive()) {
                        continue WAITLOOP;
                    }
                }
                // If we get here, no thread was still alive, we can go on.
                break;
            } while (true);
            if (failed[0]) {
                fail("Failed to create dir in parallel");
                break;
            }
        }
    }

    @Test
    public void testCDXFilter() {
        File testDir = TestInfo.CDX_FILTER_TEST_DATA_DIR;
        File[] foundFiles = testDir.listFiles(FileUtils.CDX_FILE_FILTER);
        Set<String> fileNames = new HashSet<String>();
        for (File f : foundFiles) {
            fileNames.add(f.getName());
        }
        assertEquals(
                TestInfo.CDX_FILTER_TEST_CDX_FILES, fileNames, "CDX_FILE_FILTER should accept exactly the occurring .cdx-files");
    }

    @Test
    public void testConstantPatterns() {
        assertTrue("file.arc.gz".matches(".*" + FileUtils.ARC_PATTERN), "Should match");
        assertTrue("file.ARC".matches(".*" + FileUtils.ARC_PATTERN), "Should match");
        assertTrue("file.aRc.GZ".matches(".*" + FileUtils.ARC_PATTERN), "Should match");
        assertFalse("file.ARC.open".matches(".*" + FileUtils.ARC_PATTERN), "Should NOT match");
        assertTrue("file.arc.gz.open".matches(".*" + FileUtils.OPEN_ARC_PATTERN), "Should match");
        assertTrue("file.ARC.OPEN".matches(".*" + FileUtils.OPEN_ARC_PATTERN), "Should match");
        assertTrue("file.arc.GZ.OpEn".matches(".*" + FileUtils.OPEN_ARC_PATTERN), "Should match");
        assertFalse("file.ARC.open.txt".matches(".*" + FileUtils.OPEN_ARC_PATTERN), "Should NOT match");
    }

    @Test
    public void testGetEphemeralInputStream() throws Exception {
        // Check that closing removes the file
        File f = File.createTempFile("foo", "bar", WORKING);
        InputStream in = FileUtils.getEphemeralInputStream(f);
        assertTrue(f.exists(), "Temp file should exist before close");
        in.close();
        assertFalse(f.exists(), "Temp file should disappear at close");
    }

    /**
     * Tests that the new makeValidFile method behaves as designed. It must either return a valid file, or throw an
     * IOException.
     */
    @Test
    public void testMakeValidFileFromExistingMakeAValidFileFromExisting() {
        // Make a valid file by a valid file name
        File existingFile = new File(WORKING, "emptyfile.txt");
        assertNotNull(existingFile);
        assertTrue(existingFile.isFile());
        File f = FileUtils.makeValidFileFromExisting(existingFile.getAbsolutePath());
        // Test it
        assertNotNull(f);
        assertTrue(f.isFile());
    }

    @Test
    public void testMakeValidFileFromExistingMakeAnInvalidFileFromNonExisting() {
        try {
            FileUtils.makeValidFileFromExisting(NO_SUCH_FILE.getAbsolutePath());
            fail("Expected an IOFailure exception from attaching to non-existing file.");
        } catch (IOFailure e) {
            // This is intended behaviour
        }
    }

    @Test
    public void testCreateUniqueTempDir() throws Exception {
        // This test cannot ensure the concurrency properties, but it can
        // at least check single behaviour
        File checkDir = new File(TestInfo.TEMPDIR, "checkUniques");
        FileUtils.createDir(checkDir);
        int prevCount = checkDir.list().length;
        String prefix = "myPrefix";
        File newDir = FileUtils.createUniqueTempDir(checkDir, prefix);
        assertNotNull(newDir, "Should return non-null");
        assertTrue(newDir.isDirectory(), "Returned dir should exist");
        assertEquals(newDir.getParentFile().getCanonicalPath(),
                checkDir.getCanonicalPath(), "Returned dir should be under checkDir");
        assertEquals(prevCount + 1, checkDir.list().length, "Exactly one more dir should have been made");

        // Error cases
        try {
            FileUtils.createUniqueTempDir(null, prefix);
            fail("Should fail on null dir");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            FileUtils.createUniqueTempDir(checkDir, null);
            fail("Should fail on null dir");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            FileUtils.createUniqueTempDir(TestInfo.INVALIDXML, prefix);
            fail("Should not be able to make dir under file");
        } catch (ArgumentNotValid e) {
            StringAsserts.assertStringContains("Should mention file", TestInfo.INVALIDXML.getName(), e.getMessage());
        }

        try {
            FileUtils.createUniqueTempDir(new File(TestInfo.TEMPDIR, "foo"), prefix);
            fail("Should not be able to make dir under non-existing dir");
        } catch (ArgumentNotValid e) {
            StringAsserts.assertStringContains("Should mention file", "foo", e.getMessage());
        }

    }

    @Test
    public void testReadLastLine() throws Exception {
        try {
            FileUtils.readLastLine(null);
            fail("Expected ArgumentNotValid on null value");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            FileUtils.readLastLine(new File("NonExistingFile"));
            fail("Expected ArgumentNotValid on not readable file");
        } catch (ArgumentNotValid e) {
            // expected
        }

        assertEquals(TestInfo.LAST_LINE_TEXT,
                FileUtils.readLastLine(TestInfo.FILE_WITH_NEWLINE_AT_END), "Must get correct last line");

        assertEquals(TestInfo.LAST_LINE_TEXT,
                FileUtils.readLastLine(TestInfo.FILE_WITH_NEWLINE_AT_END), "Must get correct last line");

        assertEquals(TestInfo.LAST_LINE_TEXT,
                FileUtils.readLastLine(TestInfo.FILE_WITH_ONE_LINE), "Must get correct last line");

        assertEquals("", FileUtils.readLastLine(TestInfo.EMPTY_FILE), "Must get correct last line");
    }

    @Test
    public void testAppendToFile() {
        File testFile = new File(WORKING, "test");
        FileUtils.appendToFile(testFile);
        assertEquals(0, FileUtils.countLines(testFile), "Should have no lines in file, but existing file");
        FileUtils.appendToFile(testFile, "A single line");
        CollectionAsserts.assertListEquals("Should have one line in file", FileUtils.readListFromFile(testFile),
                "A single line");
        FileUtils.appendToFile(testFile, "Another line", "and then one");
        CollectionAsserts.assertListEquals("Should have three lines in file", FileUtils.readListFromFile(testFile),
                "A single line", "Another line", "and then one");
        FileUtils.appendToFile(testFile, "A broken\nline");
        CollectionAsserts.assertListEquals("Should have five lines in file", FileUtils.readListFromFile(testFile),
                "A single line", "Another line", "and then one", "A broken", "line");
    }


    /**
     * Unittest that tests the method {@link FileUtils#formatFilename(String)}.
     */
    @Test
    public void testFormatFilename() {
        // Check that spaces, the '+' and ':' character is replaced by
        // underscores, and other strings are left untouched

        final String previousFilenameOne = "royal library:+.txt";
        final String resultingFilenameOne = "royal_library__.txt";
        assertEquals( resultingFilenameOne,
                FileUtils.formatFilename(previousFilenameOne),"Illegal characters should have replaced by underscores");

        final String previousFilenameTwo = "RoyalLibrary.txt";
        final String resultingFilenameTwo = "RoyalLibrary.txt";
        assertEquals(resultingFilenameTwo,
                FileUtils.formatFilename(previousFilenameTwo), "Strings with no illegal characters should have been left untouched");
    }

    @Test
    public void testHasFiles() {

        try {
            FileUtils.hasFiles(null);
            fail("Should throw ArgumentNotValid, if File object null");
        } catch (ArgumentNotValid e) {
            // Expected
        }
        File NonDir = new File("DirThatDoesNotExist");
        try {
            FileUtils.hasFiles(NonDir);
            fail("Should throw ArgumentNotValid, if File object is not a directory");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        File ExistingDir = new File("DirThatDoesExist");
        FileUtils.removeRecursively(ExistingDir);
        ExistingDir.mkdirs();
        assertFalse(FileUtils.hasFiles(ExistingDir), "Should be false");
        File fileInExistingDir = new File(ExistingDir, "newFile");
        FileUtils.writeBinaryFile(fileInExistingDir, "contents".getBytes());
        assertTrue(FileUtils.hasFiles(ExistingDir), "Should now be true");
        FileUtils.removeRecursively(ExistingDir);
    }

    /**
     * Unittest that tests the method {@link FileUtils#getHumanReadableFileSize(File)}.
     */
    @Test
    public void testGetHumanReadableFileSize() {
        // test on a directory with multiple files
        String outputOne = FileUtils.getHumanReadableFileSize(SMALL_COMPRESSED_INDEX_DIR);


        assertTrue(outputOne.equals("5.88 Kbytes"), "Wrong output, was " + outputOne);

        // test on a single files < 1 Kbyte and > 1 Kbyte
        String outputTwo = FileUtils.getHumanReadableFileSize(SMALL_FILE);
        assertTrue(outputTwo.equals(SMALL_FILE.length() + " bytes"), "Wrong output, was " + outputTwo);

        String outputThree = FileUtils.getHumanReadableFileSize(RATHER_BIG_FILE);
        assertTrue(outputThree.equals("5.6 Kbytes"), "Wrong output, was " + outputThree);
    }
}
