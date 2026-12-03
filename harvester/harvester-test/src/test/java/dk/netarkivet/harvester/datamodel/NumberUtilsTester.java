/*
 * #%L
 * Netarchivesuite - harvester - test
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
package dk.netarkivet.harvester.datamodel;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit test for the utility class NumberUtils. TODO Move class to the common package.
 */
public class NumberUtilsTester {
    /**
     * Test minimum where -1 means infinite
     */
    @Test
    public void testMinInf() throws Exception {
        assertEquals(Long.MAX_VALUE, NumberUtils.minInf(-1L, Long.MAX_VALUE), "-1 is greater than all");
        assertEquals(Long.MAX_VALUE, NumberUtils.minInf(Long.MAX_VALUE, -1L), "-1 is greater than all");
        assertEquals(0L, NumberUtils.minInf(-1L, 0), "-1 is greater than all");
        assertEquals(0L, NumberUtils.minInf(0, -1L), "-1 is greater than all");
        assertEquals(-1L, NumberUtils.minInf(-1L, -1L), "-1 and -1 gives -1");
        assertEquals(42L, NumberUtils.minInf(42L, 54L), "On non-infinite, give smallest");
        assertEquals(42L, NumberUtils.minInf(54L, 42L), "On non-infinite, give smallest");
        assertEquals(42L, NumberUtils.minInf(42L, 42L), "On non-infinite, give smallest");
    }

    /**
     * Test comparing where -1 means infinite
     */
    @Test
    public void testCompareInf() throws Exception {
        assertEquals(1, NumberUtils.compareInf(-1L, Long.MAX_VALUE), "-1 is greater than all");
        assertEquals(-1, NumberUtils.compareInf(Long.MAX_VALUE, -1L), "-1 is greater than all");
        assertEquals(1, NumberUtils.compareInf(-1L, 0), "-1 is greater than all");
        assertEquals(-1, NumberUtils.compareInf(0, -1L), "-1 is greater than all");
        assertEquals(0, NumberUtils.compareInf(-1L, -1L), "-1 and -1 are equal");
        assertEquals(-1, NumberUtils.compareInf(42L, 54L), "On non-infinite, compare");
        assertEquals(1, NumberUtils.compareInf(54L, 42L), "On non-infinite, compare");
        assertEquals(0, NumberUtils.compareInf(42L, 42L), "On non-infinite, compare");
    }

    @Test
    public void testToPrimitiveArray() {
        List<Double> emptyList = new ArrayList<Double>();
        double[] doubles = NumberUtils.toPrimitiveArray(emptyList);
        assertEquals(0, doubles.length);
        List<Double> notEmptyList = new ArrayList<Double>();
        double the42double = 42L;
        double the22double = 22L;
        notEmptyList.add(Double.valueOf(the42double));
        notEmptyList.add(Double.valueOf(the22double));
        doubles = NumberUtils.toPrimitiveArray(notEmptyList);
        assertTrue(doubles.length == 2);
        boolean found42Value = false;
        boolean found22Value = false;
        double firstDouble = doubles[0];
        double secondDouble = doubles[1];
        if (firstDouble == the42double || secondDouble == the42double) {
            found42Value = true;
        }
        if (firstDouble == the22double || secondDouble == the22double) {
            found22Value = true;
        }

        assertTrue(found22Value);
        assertTrue(found42Value);

    }
}
