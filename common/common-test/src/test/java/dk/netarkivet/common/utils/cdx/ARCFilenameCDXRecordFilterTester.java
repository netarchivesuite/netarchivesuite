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
 * Performs unit tests of the ARCFilenameCDXRecordFilter. Implicitly tests both SimpleCDXRecordFilter and
 * CDXRecordFilter
 */
public class ARCFilenameCDXRecordFilterTester {

    @Test
    public void testConstructor() {
        new ARCFilenameCDXRecordFilter("NETARKIVET_00001.*", "filter1");
    }

    @Test
    public void testGetFiltername() {
        SimpleCDXRecordFilter cdxfil = new ARCFilenameCDXRecordFilter("NETARKIVET_00001.*", "filter1");
        assertEquals(cdxfil.getFilterName(), "filter1", "Filtername are not the same !");
    }

    @Test
    public void testNullFiltername() {
        assertThrows(ArgumentNotValid.class,
                () -> new ARCFilenameCDXRecordFilter("NETARKIVET_00001.*", null),
                "ArgumentNotValid should have been thrown!");
    }

    @Test
    public void testEmptyFiltername() {
        assertThrows(ArgumentNotValid.class,
                () -> new ARCFilenameCDXRecordFilter("NETARKIVET_00001.*", ""),
                "ArgumentNotValid should have been thrown!");
    }

    @Test
    public void testEmptyFilenamePattern() {
        assertThrows(ArgumentNotValid.class,
                () -> new ARCFilenameCDXRecordFilter("", "filter1"),
                "ArgumentNotValid should have been thrown!");
    }

    @Test
    public void testNullFilenamePattern() {
        assertThrows(ArgumentNotValid.class,
                () -> new ARCFilenameCDXRecordFilter(null, "filter1"),
                "ArgumentNotValid should have been thrown!");
    }
}
