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
package dk.netarkivet.common.tools;

import dk.netarkivet.testutils.ARCTestUtils;
import dk.netarkivet.testutils.preconfigured.MoveTestFiles;
import dk.netarkivet.testutils.preconfigured.PreserveStdStreams;
import dk.netarkivet.testutils.preconfigured.PreventSystemExit;
import org.archive.io.ArchiveRecord;
import org.archive.io.arc.ARCReader;
import org.archive.io.arc.ARCReaderFactory;
import org.archive.io.arc.ARCRecord;
import org.archive.io.arc.ARCRecordMetaData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test for the ArcMerge tool.
 */
public class ArcMergeTester {

    private PreventSystemExit pse = new PreventSystemExit();
    private PreserveStdStreams pss = new PreserveStdStreams();
    private MoveTestFiles mtf = new MoveTestFiles(TestInfo.DATA_DIR, TestInfo.WORKING_DIR);

    /**
     * Asserts that the given ARCRecord has the specified uri, mimetype and content.
     */
    private static void assertMatches(ArchiveRecord record, String uri, String mime, String content) {
        ARCRecord arcRecord = (ARCRecord) record;
        ARCRecordMetaData meta = arcRecord.getMetaData();
        assertEquals(uri, meta.getUrl(), "Should record the object under the original URI");
        assertEquals(mime, meta.getMimetype(), "Should indicate the original MIME type");
        String foundContent = ARCTestUtils.readARCRecord(arcRecord);
        assertEquals(content, foundContent, "Should copy content unchanged");
    }

    @BeforeEach
    public void setUp() {
        mtf.setUp();
        pss.setUp();
        pse.setUp();
    }

    @AfterEach
    public void tearDown() {
        pse.tearDown();
        pss.tearDown();
        mtf.tearDown();
    }

    @Test
    public void testMain() throws IOException {
        File arcFile = new File(TestInfo.WORKING_DIR, "output.arc");
        PrintStream myOut = new PrintStream(new FileOutputStream(arcFile));
        try {
            System.setOut(myOut);
            ArcMerge.main(new String[]{TestInfo.ARC1.getAbsolutePath(), TestInfo.ARC2.getAbsolutePath(),
                    TestInfo.ARC3.getAbsolutePath()});
        } catch (SecurityException e) {
            assertEquals(0, pse.getExitValue(), "Should have exited normally");
        }
        myOut.close();
        // Put an ARCReader on top of the file.
        ARCReader r = ARCReaderFactory.get(arcFile);
        Iterator<ArchiveRecord> it = r.iterator();
        assertTrue(it.hasNext());
        assertNotNull(it.next()); // Skip ARC file header
        // Read the three records, checking mime-type, uri and content.
        assertTrue(it.hasNext());
        assertMatches(it.next(), TestInfo.ARC1_URI, TestInfo.ARC1_MIME, TestInfo.ARC1_CONTENT);
        assertTrue(it.hasNext());
        assertMatches(it.next(), TestInfo.ARC2_URI, TestInfo.ARC2_MIME, TestInfo.ARC2_CONTENT);
        assertTrue(it.hasNext());
        assertMatches(it.next(), TestInfo.ARC3_URI, TestInfo.ARC3_MIME, TestInfo.ARC3_CONTENT);
        // No more records, please.
        assertFalse(it.hasNext(), "Should only have the file header + given records");
    }

}
