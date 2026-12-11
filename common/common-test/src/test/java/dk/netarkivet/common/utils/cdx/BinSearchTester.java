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
package dk.netarkivet.common.utils.cdx;

import dk.netarkivet.common.utils.IteratorUtils;
import dk.netarkivet.testutils.ReflectUtils;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit test for the BinSearch class.
 */
public class BinSearchTester {

    /**
     * Wrapper around getLinesInFile that turns them into a List.
     *
     * @param file The file to search in
     * @param find The string to look for in the file.
     * @return a List of lines that matches the String given by arg find.
     */
    private static List<String> findLinesInFile(File file, String find) {
        return IteratorUtils.toList(BinSearch.getLinesInFile(file, find).iterator());
    }

    /**
     * Test that getLinesInFile(File, String) returns the expected lines. Uses the locally defined wrapper method
     * findLinesInFile.
     */
    @Test
    public void testGetLinesInFile() throws IOException {
        // Test a failing search
        assertEquals(0,
                findLinesInFile(TestInfo.CDX_FILE1, "http://fnord/").size(), "Should get no results for non-existing domain");
        // Test a search beyond the end
        assertEquals(0,
                findLinesInFile(TestInfo.CDX_FILE1, "http://xenophile.dk/").size(), "Should get no results for past-the-end domain");
        // Test a search beyond the start
        assertEquals(0,
                findLinesInFile(TestInfo.CDX_FILE1, "dns:101").size(), "Should get no results for past-the-start domain");
        // Test a simple search
        List<String> playerUrls = findLinesInFile(TestInfo.CDX_FILE1, "http://player.");
        assertEquals(4, playerUrls.size(), "Should get exactly 4 lines for player.");
        assertTrue(playerUrls.get(0).startsWith("http://player.localeyes.tv/entry.asp"), "Should have right line first");
        assertTrue(playerUrls.get(1).startsWith(
                "http://player.localeyes.tv/graphics/" + "copyright_m_logo.gif"), "Should have other line next");

        List<String> serverDkUrls = findLinesInFile(TestInfo.CDX_FILE1, "http://server-dk.");
        assertEquals(5, serverDkUrls.size(), "Should get exactly 5 lines for server-dk");
        assertTrue(serverDkUrls.get(0).startsWith("http://server-dk.imrworldwide.com/ "), "Should have root first");
        assertTrue(serverDkUrls.get(1)
                .startsWith("http://server-dk.imrworldwide.com/ "), "Should have root second, too");
        assertTrue(serverDkUrls.get(2).startsWith("http://server-dk.imrworldwide.com/a1.js "),
                "Should have different thing third");

        // Test that the Iterable can be reused
        Iterable<String> lines = BinSearch.getLinesInFile(TestInfo.CDX_FILE1, "http://server-dk.");
        int count1 = IteratorUtils.toList(lines.iterator()).size();
        int count2 = IteratorUtils.toList(lines.iterator()).size();
        assertEquals(5, count1, "Should still get 5 lines for server-dk");
        assertEquals(count1, count2, "Should get the same amount second time around");
    }

    /**
     * Test that skipToLine goes to the expected place, and puts the file pointer there.
     *
     * @throws Exception
     */
    @Test
    public void testSkipToLine() throws Exception {
        Method m = BinSearch.class.getDeclaredMethod("skipToLine", new Class[]{RandomAccessFile.class, Long.TYPE});
        m.setAccessible(true);
        RandomAccessFile f = new RandomAccessFile(TestInfo.SORTED_CDX_FILE, "r");
        // Test at start of line
        Long l = (Long) m.invoke(null, f, 24859); // 342-line
        assertEquals(25041, l.longValue(), "Should have 343-line returned");
        assertEquals(l.longValue(), f.getFilePointer(), "File should be at returned value");
        // Test just before start of line
        l = (Long) m.invoke(null, f, 24858);
        assertEquals(24859, l.longValue(), "Should have 342-line returned");
        assertEquals(l.longValue(), f.getFilePointer(), "File should be at returned value");
        // Test just after start of line
        l = (Long) m.invoke(null, f, 25042);
        assertEquals(25223, l.longValue(), "Should have 344-line returned");
        assertEquals(l.longValue(), f.getFilePointer(), "File should be at returned value");
    }

    /**
     * Test that findMiddleLine can actually find the right middle line.
     */
    @Test
    public void testFindMiddleLine() throws Exception {
        Method m = ReflectUtils.getPrivateMethod(BinSearch.class, "findMiddleLine", RandomAccessFile.class, Long.TYPE,
                Long.TYPE);
        RandomAccessFile f = new RandomAccessFile(TestInfo.SORTED_CDX_FILE, "r");
        // This file has linestarts at 24859, 25041, 25223, 25406 consecutively
        Long l = (Long) m.invoke(null, f, 24859, 25223);
        assertEquals(25041, l.longValue(), "Should have given line in middle");
        assertEquals(l.longValue(), f.getFilePointer(), "Should have file pointer at the right place");
        l = (Long) m.invoke(null, f, 24859, 25041);
        assertEquals(-1, l.longValue(), "Should have given -1");
        l = (Long) m.invoke(null, f, 24859, 25406);
        assertEquals(25223, l.longValue(), "Should have found a line in between");
        assertEquals(l.longValue(), f.getFilePointer(), "Should have file pointer at the right place");
        // This unit test is not complete.

    }
}
