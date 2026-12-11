package dk.netarkivet.harvester.webinterface.hadoop;

import dk.netarkivet.common.exceptions.IOFailure;
import dk.netarkivet.common.hadoop.HadoopMiniClusterTestCase;
import dk.netarkivet.common.utils.FileUtils;
import dk.netarkivet.common.utils.hadoop.HadoopJobTool;
import dk.netarkivet.common.utils.hadoop.HadoopJobUtils;
import dk.netarkivet.harvester.webinterface.TestInfo;
import dk.netarkivet.testutils.StringAsserts;
import dk.netarkivet.testutils.preconfigured.MoveTestFiles;
import dk.netarkivet.viewerproxy.webinterface.hadoop.CrawlLogExtractionMapper;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.util.Tool;
import org.apache.hadoop.util.ToolRunner;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CrawlLogExtractionMapperTester extends HadoopMiniClusterTestCase {
    private static final File WORKING_DIR = new File(TestInfo.BASE_DIR, "working");
    private static MoveTestFiles mtf;
    private final File WARC_FILE = new File(WORKING_DIR, "2-metadata-1.warc");
    private final File ARC_FILE = new File(WORKING_DIR, "2-metadata-1.arc");

    /**
     * Helper method to create temp file for storage of result
     *
     * @param uuidSuffix Suffix of temp file.
     * @return a new temp File.
     */
    private static File createTempResultFile(String uuidSuffix) {
        File tempFile;
        try {
            tempFile = File.createTempFile("temp", uuidSuffix + ".txt");
            tempFile.deleteOnExit();
        } catch (IOException e) {
            throw new IOFailure("Unable to create temporary file", e);
        }
        return tempFile;
    }

    @BeforeEach
    public void setUp() throws IOException {
        mtf = new MoveTestFiles(TestInfo.ORIGINALS_DIR, WORKING_DIR);
        mtf.setUp();
        // There is probably a better solution, but would need 2 working dirs if using MoveTestFiles since it deletes working dir on setUp()
        for (File file : TestInfo.WARC_ORIGINALS_DIR.listFiles()) {
            FileUtils.copyFile(file, new File(WORKING_DIR, file.getName()));
        }
    }

    @Test
    public void testGetCrawlLogWARCMetadataFile() throws Exception {
        String outputURI = "hdfs://localhost:" + hdfsCluster.getNameNodePort() + "/" + UUID.randomUUID().toString();
        // Write the input lines to the the input file
        File jobInputFile = File.createTempFile("tmp", UUID.randomUUID().toString());
        org.apache.commons.io.FileUtils.writeStringToFile(jobInputFile, "file://" + WARC_FILE.getAbsolutePath());
        jobInputFile.deleteOnExit();
        String regex = ".*(https?:\\/\\/(www\\.)?|dns:|ftp:\\/\\/)([\\w_-]+\\.)?([\\w_-]+\\.)?([\\w_-]+\\.)?"
                + "netarkivet.dk" + "($|\\/|\\w|\\s).*";
        conf.set("regex", regex);


        // Start the job
        try {
            Tool job = new HadoopJobTool(conf, new CrawlLogExtractionMapper());
            int exitCode = ToolRunner.run(conf, job,
                    new String[]{"file://" + jobInputFile.toString(), outputURI});
            assertEquals(0, exitCode); // job success

            List<String> crawlLogLines = HadoopJobUtils.collectOutputLines(fileSystem, new Path(outputURI));
            final String uuid = UUID.randomUUID().toString();
            File tempFile = createTempResultFile(uuid);
            File sortedTempFile = createTempResultFile(uuid + "-sorted");
            FileUtils.writeCollectionToFile(tempFile, crawlLogLines);
            FileUtils.sortCrawlLogOnTimestamp(tempFile, sortedTempFile);
            FileUtils.remove(tempFile);
            List<String> lines = FileUtils.readListFromFile(sortedTempFile);
            //lines.forEach(System.out::println);
            assertTrue(lines.size() > 0, "Should have found a result, but found none");
            StringAsserts.assertStringContains("First line should be dns", "dns:", lines.get(0));

            StringAsserts.assertStringContains("Last line should be netarkivet.dk", "netarkivet.dk",
                    lines.get(lines.size() - 1));
            assertEquals(161, lines.size(), "Should have 161 lines");
        } finally {
            fileSystem.delete(new Path(outputURI), true);
        }
    }

    @Test
    public void testGetCrawlLogARCMetadataFile() throws Exception {
        String outputURI = "hdfs://localhost:" + hdfsCluster.getNameNodePort() + "/" + UUID.randomUUID().toString();
        // Write the input lines to the the input file
        File jobInputFile = File.createTempFile("tmp", UUID.randomUUID().toString());
        org.apache.commons.io.FileUtils.writeStringToFile(jobInputFile, "file://" + ARC_FILE.getAbsolutePath());
        jobInputFile.deleteOnExit();
        String regex = ".*(https?:\\/\\/(www\\.)?|dns:|ftp:\\/\\/)([\\w_-]+\\.)?([\\w_-]+\\.)?([\\w_-]+\\.)?"
                + "netarkivet.dk" + "($|\\/|\\w|\\s).*";
        conf.set("regex", regex);

        // Start the job
        try {
            Tool job = new HadoopJobTool(conf, new CrawlLogExtractionMapper());
            int exitCode = ToolRunner.run(conf, job,
                    new String[]{"file://" + jobInputFile.toString(), outputURI});
            assertEquals(0, exitCode); // job success

            List<String> crawlLogLines = HadoopJobUtils.collectOutputLines(fileSystem, new Path(outputURI));
            final String uuid = UUID.randomUUID().toString();
            File tempFile = createTempResultFile(uuid);
            File sortedTempFile = createTempResultFile(uuid + "-sorted");
            FileUtils.writeCollectionToFile(tempFile, crawlLogLines);
            FileUtils.sortCrawlLogOnTimestamp(tempFile, sortedTempFile);
            FileUtils.remove(tempFile);
            List<String> lines = FileUtils.readListFromFile(sortedTempFile);
            //lines.forEach(System.out::println);
            assertTrue(lines.size() > 0, "Should have found a result, but found none");
            StringAsserts.assertStringContains("First line should be dns", "dns:", lines.get(0));
            assertEquals(126, lines.size(), "Should have 126 lines (2 dns, 1 netarchive.dk, 121 netarkivet.dk, "
                    + "and 2 www.netarkivet.dk)");
        } finally {
            fileSystem.delete(new Path(outputURI), true);
        }
    }

    @AfterEach
    public void tearDown() {
        mtf.tearDown();
    }
}