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

import dk.netarkivet.common.distribute.arcrepository.Replica;
import dk.netarkivet.common.exceptions.IOFailure;
import dk.netarkivet.common.utils.FileUtils;
import dk.netarkivet.testutils.CollectionAsserts;
import dk.netarkivet.testutils.preconfigured.MoveTestFiles;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unittest for the class WorkFiles.
 */
public class WorkFilesTester {
    private MoveTestFiles mtf = new MoveTestFiles(TestInfo.ORIGINALS_DIR, TestInfo.WORKING_DIR);

    @BeforeEach
    public void setUp() throws Exception {
        mtf.setUp();
    }

    @AfterEach
    public void tearDown() throws Exception {
        mtf.tearDown();
    }

    @Test
    public void testGetSortedFile() throws Exception {
        File f = new File(TestInfo.WORKING_DIR, "does-not-exist");
        assertFalse(f.exists(), "Input file should not exist at start");
        final List<String> list1 = Arrays.asList(new String[]{"foo", "bar", "baz", "qux", "qux"});
        FileUtils.writeCollectionToFile(f, list1);
        File sortedFileRaw = new File(TestInfo.WORKING_DIR, "sorted.txt").getAbsoluteFile();
        assertFalse(sortedFileRaw.exists(), "Sorted version should not exist before asking for it");
        File sortedFileGen = WorkFiles.getSortedFile(f).getAbsoluteFile();
        assertEquals(sortedFileRaw, sortedFileGen, "Sorted file should have the expected name");
        assertTrue(sortedFileGen.exists(), "Sorted version should exist after asking for it");
        Collections.sort(list1);
        CollectionAsserts.assertIteratorEquals("Should have same order contents", list1.iterator(), FileUtils
                .readListFromFile(sortedFileGen).iterator());

        final List<String> list2 = Arrays.asList(new String[]{"foo2", "bar3", "baz4", "qux", "qux"});

        FileUtils.writeCollectionToFile(f, list2);
        File sortedFileGen2 = WorkFiles.getSortedFile(f);
        assertEquals(sortedFileRaw, sortedFileGen2, "Sorted file should have the expected name");
        assertTrue(sortedFileGen2.exists(), "Sorted version should exist after asking for it");
        Collections.sort(list2);
        CollectionAsserts.assertIteratorEquals("Should have same order contents", list2.iterator(), FileUtils
                .readListFromFile(sortedFileGen2).iterator());

        // Test that we regenerate when needing to
        sortedFileGen2.delete();
        FileUtils.writeCollectionToFile(f, list1);
        assertFalse(sortedFileRaw.exists(), "Sorted version should not exist before asking for it");
        sortedFileGen = WorkFiles.getSortedFile(f);
        assertEquals(sortedFileRaw, sortedFileGen, "Sorted file should have the expected name");
        assertTrue(sortedFileGen.exists(), "Sorted version should exist after asking for it");
        Collections.sort(list1);
        CollectionAsserts.assertIteratorEquals("Should have same order contents", list1.iterator(), FileUtils
                .readListFromFile(sortedFileGen).iterator());

        // Test that it fails without input file
        f.delete();
        try {
            sortedFileGen = WorkFiles.getSortedFile(f);
            fail("Should have thrown exception on missing input");
        } catch (IOFailure e) {
            // expected
        }

        final List<String> empty = Collections.emptyList();
        FileUtils.writeCollectionToFile(f, empty);
        sortedFileGen = WorkFiles.getSortedFile(f);
        assertEquals(empty, FileUtils.readListFromFile(sortedFileGen), "Should have no contents");

        // test date for non-existing file.
        assertEquals(
                new Date(
                        0L).getTime(), WorkFiles.getLastUpdate(Replica.getReplicaFromId("ONE"), WorkFiles.FILES_ON_BA)
                        .getTime(), "The file should have the date 'Thu Jan 01 01:00:00 CET 1970', but had: "
                        + WorkFiles.getLastUpdate(Replica.getReplicaFromId("THREE"), WorkFiles.FILES_ON_BA));
    }
}
