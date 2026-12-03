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

import java.util.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Unit tests for the DomainHistory class.
 */
public class DomainHistoryTester {

    /**
     * Tests the getmostRecentHarvestInfo() method.
     */
    @Test
    public void testGetMostRecentHarvestInfo() {
        DomainHistory h = new DomainHistory();
        assertNull(h.getMostRecentHarvestInfo("bar"), "Should be no most recent harvestInfo at construction time");
        h = setupHarvestInfos();
        assertEquals(Long.valueOf(2), h.getMostRecentHarvestInfo("bar")
                .getHarvestID(), "Most recent harvest info for bar must be #2");
        HarvestInfo hi = h.getMostRecentHarvestInfo("baz");
        assertNull(hi, "Must not get non-existing harvest info");
    }

    /**
     * Tests the getHarvestInfo() method.
     */
    @Test
    public void testGetHarvestInfo() {
        DomainHistory h = setupHarvestInfos();
        List<HarvestInfo> readhislist = new ArrayList<HarvestInfo>();

        for (Iterator<HarvestInfo> i = h.getHarvestInfo(); i.hasNext(); ) {
            readhislist.add(i.next());
        }

        HarvestInfo[] his = (HarvestInfo[]) readhislist.toArray(new HarvestInfo[0]);
        assertEquals(4, his.length, "Must have 4 harvest infos after adding them");
        assertEquals(4L, his[0].getDate().getTime(), "Must be in order by time");
        assertEquals(3L, his[1].getDate().getTime(), "Must be in order by time");
        assertEquals(2L, his[2].getDate().getTime(), "Must be in order by time");
        assertEquals(1L, his[3].getDate().getTime(), "Must be in order by time");
    }

    /**
     * Tests that two harvests on the same date of the same domain but different configurations and/or harvest
     * definitions can be recorded in harvest info.
     */
    @Test
    public void testMultipleHarvestInfoOnSameDate() throws Exception {
        DomainHistory h = new DomainHistory();
        h.addHarvestInfo(new HarvestInfo(Long.valueOf(1L), "foo", "bar", new Date(1L), 1L, 1L,
                StopReason.DOWNLOAD_COMPLETE));
        h.addHarvestInfo(new HarvestInfo(Long.valueOf(2L), "foo", "bar", new Date(1L), 1L, 1L,
                StopReason.DOWNLOAD_COMPLETE));
        h.addHarvestInfo(new HarvestInfo(Long.valueOf(2L), "foo", "foo", new Date(1L), 1L, 1L,
                StopReason.DOWNLOAD_COMPLETE));
        h.addHarvestInfo(new HarvestInfo(Long.valueOf(3L), "foo", "baz", new Date(1L), 1L, 1L,
                StopReason.DOWNLOAD_COMPLETE));
        List<HarvestInfo> readhislist = new ArrayList<HarvestInfo>();

        for (Iterator<HarvestInfo> i = h.getHarvestInfo(); i.hasNext(); ) {
            readhislist.add(i.next());
        }

        HarvestInfo[] his = (HarvestInfo[]) readhislist.toArray(new HarvestInfo[0]);
        assertEquals(4, his.length, "Must have 4 harvest infos after adding them");
        Map<Long, Integer> hdOids = new HashMap<Long, Integer>();
        Map<String, Integer> configNames = new HashMap<String, Integer>();
        for (int i = 0; i < his.length; i++) {
            Integer oidcount = (Integer) hdOids.get(his[i].getHarvestID());
            if (oidcount == null) {
                oidcount = Integer.valueOf(1);
            } else {
                oidcount = Integer.valueOf(oidcount.intValue() + 1);
            }
            hdOids.put(his[i].getHarvestID(), oidcount);
            Integer configcount = (Integer) configNames.get(his[i].getDomainConfigurationName());
            if (configcount == null) {
                configcount = Integer.valueOf(1);
            } else {
                configcount = Integer.valueOf(configcount.intValue() + 1);
            }
            configNames.put(his[i].getDomainConfigurationName(), configcount);
        }
        assertEquals(3, hdOids.keySet().size(), "Three harvestdefs");
        assertEquals(Integer.valueOf(1), hdOids.get(Long.valueOf(1L)), "One with hd1");
        assertEquals(Integer.valueOf(2), hdOids.get(Long.valueOf(2L)), "Two with hd2");
        assertEquals(Integer.valueOf(1), hdOids.get(Long.valueOf(3L)), "One with hd3");
        assertEquals(3, configNames.keySet().size(), "Three configurations");
        assertEquals(Integer.valueOf(2), configNames.get("bar"), "Two with bar");
        assertEquals(Integer.valueOf(1), configNames.get("foo"), "One with foo");
        assertEquals(Integer.valueOf(1), configNames.get("baz"), "One with baz");
    }

    private DomainHistory setupHarvestInfos() {
        DomainHistory h = new DomainHistory();
        h.addHarvestInfo(new HarvestInfo(Long.valueOf(1), "foo", "bar", new Date(1L), 1L, 1L,
                StopReason.DOWNLOAD_COMPLETE));
        h.addHarvestInfo(new HarvestInfo(Long.valueOf(2), "foo", "bar", new Date(3L), 1L, 1L,
                StopReason.DOWNLOAD_COMPLETE));
        h.addHarvestInfo(new HarvestInfo(Long.valueOf(3), "foo", "bar", new Date(2L), 1L, 1L,
                StopReason.DOWNLOAD_COMPLETE));
        h.addHarvestInfo(new HarvestInfo(Long.valueOf(4), "foo", "foo", new Date(4L), 1L, 1L,
                StopReason.DOWNLOAD_COMPLETE));
        return h;
    }

}
