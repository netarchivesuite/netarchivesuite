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
package dk.netarkivet.harvester.harvesting;

import dk.netarkivet.testutils.preconfigured.ReloadSettings;
import org.archive.net.UURI;
import org.archive.net.UURIFactory;
import org.archive.url.URIException;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of the DomainnameQueueAssignmentPolicy.
 */
@SuppressWarnings({"serial"})
public class DomainnameQueueAssignmentPolicyTester {
    /**
     * A key used for the cases when we can't figure out the URI. This is taken from parent, where it has private
     * access. Parent returns this on things like about:blank.
     */
    static final String DEFAULT_CLASS_KEY = "default...";

    @Test
    public void testGetClassKey() throws Exception {
        // Check that domain names + port numbers are extracted as expected
        assertEquals("foo.dk", getDomainName("http://www.foo.dk"), "Should find domain name from simple URL");
        assertEquals("bar.dk",
                getDomainName("http://x.y.bar.dk:8081/checkMe"), "Should find domain name for more complex URL");
        assertEquals("baz.dk",
                getDomainName("http://baz.dk/fnord"), "Should remove protocol and path from two-level URL");
        assertEquals("911.dk", getDomainName("http://20.911.dk"), "Should be able to handle numeric domain names");
        assertEquals("192.168.0.10", getDomainName("https://192.168.0.10:20/foo"), "Should find IP address from URL");
        assertEquals("11.dk", getDomainName("http://192.168.0.11.dk"), "Should not attempt to parse IP-like URL as IP");
        assertEquals("12.dk", getDomainName("http://168.0.12.dk:192"), "Should not attempt to parse IP-like URL as IP");

        // As of July 18th 'barbar' is not a public suffix but 'bar' is:  
        // https://www.publicsuffix.org/list/public_suffix_list.dat
        String illegalHostname = "x.fnord.barbar";
        assertEquals(illegalHostname,
                getDomainName("http://" + illegalHostname), "Should return original key on illegal hostname");

        //TODO this returns DEFAULT_CLASS_KEY at the moment, but should return "foo.dk"
        //assertEquals("Should get domain name for DNS request", "foo.dk", getDomainName("dns:bar.foo.dk"));
        assertEquals(DEFAULT_CLASS_KEY, getDomainName("dns:bar.foo.dk"), "Should get domain name for DNS request");

        // See bug 649 for this test.
        assertEquals(DEFAULT_CLASS_KEY, getDomainName("about:blank"), "Should return default key on illegal scheme");

    }

    @Test
    public void testTopLevelDomains() throws URIException {
        ReloadSettings rs = new ReloadSettings(new File(TestInfo.ORIGINALS_DIR, "topLevelDomains_settings.xml"));
        rs.setUp();

        assertEquals("free.fr", getDomainName("http://test.free.fr"));
        assertEquals("test.asso.fr", getDomainName("http://test.asso.fr"));

        rs.tearDown();
    }

    /**
     * Get the domain name part of a string same way as the harvester does.
     *
     * @param s
     * @return the domain name part of a string same way as the harvester does.
     * @throws URIException
     */
    private String getDomainName(String s) throws URIException {
        DomainnameQueueAssignmentPolicy policy = new DomainnameQueueAssignmentPolicy();
        UURI uri = UURIFactory.getInstance(s);
        //System.out.println(uri);
        return policy.getCoreKey(uri);
    }
}
