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

import dk.netarkivet.common.exceptions.ArgumentNotValid;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit-tests for class CDXRecord.
 */
public class CDXRecordTester {
    /**
     * Test, that the constructor throws an ArgumentNotValid in case of: 1) argument is null; 2) bad number fields (<
     * 7).
     */
    @Test
    public void testContructorBadArguments1() {
        assertThrows(ArgumentNotValid.class,
                () -> new CDXRecord((String[]) null),
                "null as argument should throw argumentNotValid");
    }

    @Test
    public void testContructorBadArguments2() {
        String[] fields = new String[]{};

        assertThrows(ArgumentNotValid.class,
                () -> new CDXRecord(fields),
                "less than 7 fields should throw argumentNotValid");
    }

    /**
     * Test, that the constructor reacts correctly in case of length of argument is 7 or more. TODO: Shouldn't we log,
     * if fields.length > 7
     */
    @Test
    public void testContructorValidArguments() {
        String[] fields = new String[]{"http://netarkivet.dk/index.html", "194.255.126.118", "20040511211314",
                "image/jpeg", "4202", "fyensdk.arc", "422381", "5aae10cf1c10572a240a99ec2a1b3bd7"};
        CDXRecord cr = new CDXRecord(fields);
        assertEquals(fields[0], cr.getURL(), "URI is not correctly saved in object");
        assertEquals(fields[1], cr.getIP(), "IP is not correctly saved in object");
        assertEquals(fields[2], cr.getDate(), "Timestamp is not correctly saved in object");
        assertEquals(fields[3], cr.getMimetype(), "Mimetype is not correctly saved in object");
        assertEquals(Long.parseLong(fields[4]), cr.getLength(), "Length is not correctly saved in object");
        assertEquals(fields[5], cr.getArcfile(), "Arcfile is not correctly saved in object");
        assertEquals(Long.parseLong(fields[6]), cr.getOffset(), "Offset is not correctly saved in object");
    }

}
