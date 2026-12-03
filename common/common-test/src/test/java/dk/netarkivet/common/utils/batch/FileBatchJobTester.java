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

package dk.netarkivet.common.utils.batch;

import dk.netarkivet.common.exceptions.NotImplementedException;
import dk.netarkivet.testutils.Serial;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

import static dk.netarkivet.testutils.CollectionUtils.list;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A tester suite for an abstract class? Yes, it's true!
 */

@SuppressWarnings({"serial"})
public class FileBatchJobTester {

    /**
     * Tests that the simplest concretization of this class is serializable
     */
    @Test
    public void testSerializability() throws IOException, ClassNotFoundException {
        FileBatchJob f1 = new ConcreteFileBatchJob();
        f1.processOnlyFileNamed("helloWorld");
        FileBatchJob f2 = (FileBatchJob) Serial.serial(f1);
        assertEquals(significantState(f1),
                significantState(f2), "Should have the same state before and after " + "serialization ");
    }

    private String significantState(FileBatchJob f) {
        return f.getFilenamePattern().pattern();
    }

    @Test
    public void testProcessOnlyFilesNamed() throws Exception {
        FileBatchJob f1 = new ConcreteFileBatchJob();
        assertEquals(".*", f1.getFilenamePattern().pattern(), "Should match everything from the start");
        List<String> filenames = new ArrayList<String>();
        filenames.add("foo");
        filenames.add("bar");
        f1.processOnlyFilesNamed(filenames);
        assertEquals("(\\Qfoo\\E|\\Qbar\\E)", f1
                .getFilenamePattern().pattern(), "Should have set a regular expression matching the files");

        f1.processOnlyFilesNamed(new ArrayList<String>());
        assertEquals("()", f1.getFilenamePattern().pattern(), "Should give the empty regexp back");

        f1.processOnlyFilesNamed(null);
        assertEquals(".*", f1.getFilenamePattern().pattern(), "Should give an all-matching regexp back");
    }

    @Test
    public void testProcessOnlyFileNamed() throws Exception {
        FileBatchJob f1 = new ConcreteFileBatchJob();
        assertEquals(".*", f1.getFilenamePattern().pattern(), "Should match all files from start");

        f1.processOnlyFileNamed("qux");
        assertEquals("\\Qqux\\E", f1.getFilenamePattern()
                .pattern(), "Should have set a regular expression matching the file");

        // Setting this to check that it properly overrides.
        List<String> filenames = new ArrayList<String>();
        filenames.add("foo");
        filenames.add("bar");
        f1.processOnlyFilesNamed(filenames);

        f1.processOnlyFileNamed("baz");
        assertEquals("\\Qbaz\\E", f1.getFilenamePattern()
                .pattern(), "Should have set a regular expression matching the file");

        f1.processOnlyFileNamed("qux");
        assertEquals("\\Qqux\\E", f1.getFilenamePattern()
                .pattern(), "Should have set a regular expression matching the file");
    }

    @Test
    public void testProcessOnlyFilesMatching_Pattern() throws Exception {
        FileBatchJob f1 = new ConcreteFileBatchJob();
        assertEquals(".*", f1.getFilenamePattern().pattern(), "Should have .* pattern from beginning");

        f1.processOnlyFilesMatching("foo*bar");
        assertEquals("foo*bar", f1.getFilenamePattern().pattern(), "Should have stated regexp as pattern");
    }

    @Test
    public void testProcessOnlyFilesMatching_ListOfPattern() throws Exception {
        FileBatchJob f1 = new ConcreteFileBatchJob();
        assertEquals( ".*", f1.getFilenamePattern().pattern(),"Should have .* pattern from beginning");

        f1.processOnlyFilesMatching(list("foo", "bar"));
        assertEquals( "(foo|bar)", f1.getFilenamePattern().pattern(),"Should get combined pattern after setting");

        f1.processOnlyFilesMatching(list("foo*(bar|baz)", "qu*."));
        assertEquals( "(foo*(bar|baz)|qu*.)", f1
                .getFilenamePattern().pattern(),"Should get combined pattern after setting, no escapes");

        // Check that we can handle large patterns (thousands of cases)
        List<String> patterns = new ArrayList<String>(30000);
        for (int i = 0; i < 30000; i++) {
            patterns.add(i + "-[0-9]+-[0-9]+-[0-9]+-.*");
        }
        f1.processOnlyFilesMatching(patterns);
        assertTrue(
                f1.getFilenamePattern().pattern().startsWith("(" + patterns.get(0) + "|" + patterns.get(1)), "Should have combined patterns into one regexp");
    }

    private static class ConcreteFileBatchJob extends FileBatchJob {

        public void initialize(OutputStream os) {
            throw new NotImplementedException("Not implemented");
        }

        public boolean processFile(File file, OutputStream os) {
            throw new NotImplementedException("Not implemented");
        }

        public void finish(OutputStream os) {
            throw new NotImplementedException("Not implemented");
        }
    }

}
