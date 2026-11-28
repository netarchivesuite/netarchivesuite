package dk.netarkivet.harvester.datamodel;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.IOException;
import java.net.URL;

import org.junit.jupiter.api.Test;

import dk.netarkivet.common.exceptions.ArgumentNotValid;
import dk.netarkivet.common.exceptions.IllegalState;
import dk.netarkivet.common.utils.FileUtils;

public class H3HeritrixTemplateTester {

	String basicArchiveFilePrefix = "netarkivet-1-1";
	String correctTemplateName = "crawler-beans_with_placeholders.cxml";
	String incorrectTemplateName = "crawler-beans_no_placeholders.cxml";
	String incorrectSignature = "crawler-beans_without_h3_signature.cxml";

	@Test
	public void testIsDeduplicationEnabled() throws IOException {
		URL url = this.getClass().getClassLoader().getResource("heritrix3");
	    File basedir = new File(url.getFile());
	    File beansWithPlaceholders = new File(basedir, correctTemplateName);
		H3HeritrixTemplate template = new H3HeritrixTemplate(100L, FileUtils.readFile(beansWithPlaceholders));
		assertTrue(template.IsDeduplicationEnabled(), "Should be dedup enabled.");
	}

	@Test
	public void testIsDeduplicationEnabledNot() throws IOException {
		URL url = this.getClass().getClassLoader().getResource("heritrix3");
	    File basedir = new File(url.getFile());
	    File beansWithPlaceholders = new File(basedir, incorrectTemplateName);
		H3HeritrixTemplate template = new H3HeritrixTemplate(100L, FileUtils.readFile(beansWithPlaceholders));
		assertFalse(template.IsDeduplicationEnabled(), "Should not be dedup enabled");
	}

	@Test
	public void testArchiveFilePrefixSetter() {
		URL url = this.getClass().getClassLoader().getResource("heritrix3");
		assertFalse(url == null, "Link til Heritrix3 ressources is broken");
	    File basedir = new File(url.getFile());
	    //System.out.println("Heritrix3-ressources found at: " + file.getAbsolutePath());
	    File beansWithNoPlaceholders = new File(basedir, incorrectTemplateName);
	    File beansWithPlaceholders = new File(basedir, correctTemplateName);
	    
		HeritrixTemplate tBad = HeritrixTemplate.read(beansWithNoPlaceholders);
		HeritrixTemplate tOk = HeritrixTemplate.read(beansWithPlaceholders);
        assertInstanceOf(H3HeritrixTemplate.class, tOk);
        assertInstanceOf(H3HeritrixTemplate.class, tBad);
		try {
			H3HeritrixTemplate h3Template = (H3HeritrixTemplate) tBad;
			h3Template.setArchiveFilePrefix(basicArchiveFilePrefix);
			fail("Should have thrown IllegalState on missing placeholder");
		} catch (IllegalState e) {
			// Expected
		}
		
		try {
			H3HeritrixTemplate h3Template = (H3HeritrixTemplate) tOk;
			h3Template.setArchiveFilePrefix(basicArchiveFilePrefix);
		} catch (IllegalState e) {
			e.printStackTrace();
			fail("Shouldn't have thrown IllegalState with placeholder available");
		}
	}
	@Test
	public void test() {
		URL url = this.getClass().getClassLoader().getResource("heritrix3");
		assertFalse(url == null, "Link til Heritrix3 ressources is broken");
	    File basedir = new File(url.getFile());
		File beansWithOutH3Signature = new File(basedir, incorrectSignature);
		try { 
			HeritrixTemplate.read(beansWithOutH3Signature);
			fail("Should throw ArgumentNotValid exception on missing h1 or h3 signature");
		} catch (Throwable e) {
			if (!(e instanceof ArgumentNotValid)) {
				fail("ArgumentNotValid Exception expected, not " + e.getClass().getName());
			}
		}
	}

}
