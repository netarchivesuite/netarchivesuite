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

import dk.netarkivet.common.exceptions.ArgumentNotValid;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the class BitarchiveARCFile.
 */
public class BitarchiveARCFileTester {
    private static final File EXISTING_FILE = new File(TestInfo.ORIGINALS_DIR, "Upload2.ARC");
    private static final File NON__EXISTING__FILE = new File("Test2");

    @Test
    public void testBitArchiveArcFile() throws IOException {
        try {
            new BitarchiveARCFile("Test", null);
            fail("Should fail on null argument");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            new BitarchiveARCFile(null, new File("Test"));
            fail("Should fail on null argument");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            new BitarchiveARCFile("", new File("Test"));
            fail("Should fail on empty argument");
        } catch (ArgumentNotValid e) {
            // expected
        }

        try {
            new BitarchiveARCFile("Test", new File(""));
            fail("Should fail on empty argument");
        } catch (ArgumentNotValid e) {
            // expected
        }

        BitarchiveARCFile f = new BitarchiveARCFile("Test1", NON__EXISTING__FILE);
        assertEquals(f.getName(), "Test1", "File names should be the same");
        assertEquals(f.getFilePath().getCanonicalPath(),
                NON__EXISTING__FILE.getCanonicalPath(), "File paths should be the same");
        assertFalse(f.exists(), "File should not exist");

        BitarchiveARCFile f2 = new BitarchiveARCFile("Test1", EXISTING_FILE);
        assertFalse(f.exists(), "File should exist");
        assertEquals(136663, f2.getSize(), "Should get right file size");

    }
}
