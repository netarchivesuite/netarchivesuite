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

import dk.netarkivet.common.exceptions.ArgumentNotValid;
import dk.netarkivet.common.exceptions.IOFailure;
import dk.netarkivet.common.exceptions.PermissionDenied;
import dk.netarkivet.testutils.ReflectUtils;
import dk.netarkivet.testutils.StringAsserts;
import dk.netarkivet.testutils.TestFileUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileFilter;
import java.io.FilenameFilter;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the class ZipUtils.
 */
// @SuppressWarnings("resource")
public class ZipUtilsTester {

    @BeforeEach
    public void setUp() throws Exception {
        TestFileUtils.copyDirectoryNonCVS(TestInfo.FILEUTILS_DATADIR, TestInfo.TEMPDIR);
    }

    @AfterEach
    public void tearDown() throws Exception {
        FileUtils.removeRecursively(TestInfo.TEMPDIR);
    }

    @Test
    public void testZipDirectory() throws Exception {
        Set<String> files = getFileListNonDirectory();
        File zipFile = new File(TestInfo.TEMPDIR, "temp.zip");
        assertFalse(zipFile.exists(), "Zip file should not exist before");
        ZipUtils.zipDirectory(TestInfo.ZIPDIR, zipFile);
        assertTrue(zipFile.exists(), "Zip file must exist afterwards");
        ZipFile reader = new ZipFile(zipFile);
        Enumeration<? extends ZipEntry> entries = reader.entries();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            assertTrue(files.contains(entry.getName()), "Zipped file " + entry.getName() + " should be in dir");
            File file = new File(TestInfo.ZIPDIR, entry.getName());
            assertEquals(file.length(), entry.getSize(), "Should have same original size as the file");
            files.remove(entry.getName());
        }
        assertTrue(files.isEmpty(), "Should have zipped all files, but " + files + " remain");

        try {
            ZipUtils.zipDirectory(null, zipFile);
            fail("Should fail on null dir");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        try {
            ZipUtils.zipDirectory(zipFile, null);
            fail("Should fail on null file");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        try {
            ZipUtils.zipDirectory(zipFile, zipFile);
            fail("Should fail on source dir existing as file");
        } catch (ArgumentNotValid e) {
            // Expected
        }

        try {
            ZipUtils.zipDirectory(TestInfo.ZIPDIR, TestInfo.TEMPDIR);
            fail("Should fail on target existing as dir");
        } catch (IOFailure e) {
            // Expected
        }

        // Should not fail on existing zipFile
        long beforeSize = zipFile.length();
        ZipUtils.zipDirectory(TestInfo.DATADIR, zipFile);
        assertFalse(beforeSize == zipFile.length(), "Zipfile should have been overwritten");
    }

    @Test
    public void testUnzip() throws IOException {
        File unzipDir = new File(TestInfo.TEMPDIR, "unzip");
        assertFalse(unzipDir.exists(), "Unzipdir should not exist beforehand");
        ZipUtils.unzip(TestInfo.ZIPPED_DIR, unzipDir);
        assertTrue(unzipDir.exists(), "Unzipdir should have been created");
        Set<String> files = getFileListNonDirectory();
        for (String s : new ArrayList<String>(files)) {
            if (!s.equals(TestInfo.ZIPPED_DIR.getName())) {
                // Can't get zippedDir.zip to contain the right contents
                // (at least not easily), so that one is skipped.
                File unpackedFile = new File(unzipDir, s);
                assertTrue(unpackedFile.exists(), "File " + s + " should exist in unpacked dir");
                File originalFile = new File(TestInfo.ZIPDIR, s);
                assertEquals(originalFile.length(),
                        unpackedFile.length(), "File " + s + " should have same size in unpacked dir");
                assertEquals(
                        ChecksumCalculator.calculateMd5(originalFile), ChecksumCalculator.calculateMd5(unpackedFile), "MD5 should be the same on old and new file");
            }
            files.remove(s);
        }
        assertTrue(files.isEmpty(), "Should have no files left, but has " + files);

        FileUtils.removeRecursively(unzipDir);
        ZipUtils.unzip(TestInfo.ZIPPED_DIR_WITH_SUBDIRS, unzipDir);
        assertTrue(new File(unzipDir, "a").isDirectory(), "Should have dir a");
        assertTrue(new File(new File(unzipDir, "a"), "b").isFile(), "Should have file b in a");
        assertEquals(4, new File(new File(unzipDir, "a"), "b").length(), "File b should have length 4");
        assertTrue(new File(new File(unzipDir, "a"), "c").isDirectory(), "Should have dir c in b");
        assertTrue(new File(new File(new File(unzipDir, "a"), "c"), "d").isFile(), "Should have file d in c");
        assertEquals(7, new File(new File(new File(unzipDir, "a"), "c"), "d").length(), "File b should have length 7");

        try {
            ZipUtils.unzip(null, unzipDir);
            fail("Should fail on null zipfile");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            ZipUtils.unzip(TestInfo.ZIPPED_DIR, null);
            fail("Should fail on null target dir");
        } catch (ArgumentNotValid e) {
            // expected
        }

        // Output dir is file
        try {
            ZipUtils.unzip(TestInfo.ZIPPED_DIR, TestInfo.ZIPPED_DIR);
            fail("Should fail on file for target dir");
        } catch (PermissionDenied e) {
            // expected
        }

        // Input zip is not a zip file but a dir
        try {
            ZipUtils.unzip(unzipDir, unzipDir);
            fail("Should fail on dir for zipfile");
        } catch (IOFailure e) {
            // expected
        }

        // Input file is not a zip file
        try {
            ZipUtils.unzip(new File(TestInfo.ZIPDIR, "f1.arc"), unzipDir);
            fail("Should fail on non-zip zipfile");
        } catch (IOFailure e) {
            // expected
        }

    }

    private Set<String> getFileListNonDirectory() {
        File[] fileList = TestInfo.ZIPDIR.listFiles(new FileFilter() {
            public boolean accept(File pathname) {
                return !pathname.isDirectory();
            }
        });
        Set<String> files = new HashSet<String>(fileList.length);
        for (File f : fileList) {
            files.add(f.getName());
        }
        return files;
    }

    @Test
    public void testGzipFiles() throws Exception {
        Method gzipFiles = ReflectUtils.getPrivateMethod(ZipUtils.class, "gzipFiles", File.class, File.class);
        File testInputDir = new File(new File(TestInfo.TEMPDIR, "cache"), "cdxindex");
        File testOutputDir = new File(TestInfo.TEMPDIR, "gzipped");
        gzipFiles.invoke(null, testInputDir, testOutputDir);
        assertTrue(new File(testOutputDir, "1-cache.gz").exists(), "Should have output file 1");
        assertTrue(new File(testOutputDir, "4-cache.gz").exists(), "Should have output file 2");
        assertEquals(0, testOutputDir.getParentFile().list(new FilenameFilter() {
            public boolean accept(File f, String name) {
                return name.contains("tmpDir");
            }
        }).length, "Should have no tmpDir left");

        File internalDir = new File(testInputDir, "aDir");
        FileUtils.createDir(internalDir);
        FileUtils.removeRecursively(testOutputDir);
        gzipFiles.invoke(null, testInputDir, testOutputDir);
        assertTrue(new File(testOutputDir, "1-cache.gz").exists(), "Should have output file 1");
        assertTrue(new File(testOutputDir, "4-cache.gz").exists(), "Should have output file 2");
        assertFalse(new File(testOutputDir, "aDir.gz").exists(), "SHould not have output zipped dir");
        assertEquals(0, testOutputDir.getParentFile().list(new FilenameFilter() {
            public boolean accept(File f, String name) {
                return name.contains("tmpDir");
            }
        }).length, "Should have no tmpDir left");

        try {
            gzipFiles.invoke(null, null, testOutputDir);
            fail("Should fail on null input dir");
        } catch (InvocationTargetException e) {
            StringAsserts.assertStringContains("Should mention fromDir", "fromDir", e.getCause().getMessage());
        }

        try {
            gzipFiles.invoke(null, testInputDir, null);
            fail("Should fail on null output dir");
        } catch (InvocationTargetException e) {
            StringAsserts.assertStringContains("Should mention toDir", "toDir", e.getCause().getMessage());
        }

        try {
            gzipFiles.invoke(null, new File(TestInfo.TEMPDIR, "FOO"), testOutputDir);
            fail("Should fail on missing input dir");
        } catch (InvocationTargetException e) {
            StringAsserts.assertStringContains("Should mention fromDir", "FOO", e.getCause().getMessage());
        }

        try {
            gzipFiles.invoke(null, testInputDir, TestInfo.TEMPDIR);
            fail("Should fail on existing output dir");
        } catch (InvocationTargetException e) {
            StringAsserts.assertStringContains("Should mention toDir", TestInfo.TEMPDIR.getName(), e.getCause()
                    .getMessage());
        }

        assertEquals(0, testOutputDir.getParentFile().list(new FilenameFilter() {
            public boolean accept(File f, String name) {
                return name.contains("tmpDir");
            }
        }).length, "Should have no tmpDir left");
    }

}
