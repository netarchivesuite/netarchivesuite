package dk.netarkivet.common.webinterface;

import org.apache.catalina.core.StandardContext;

public interface WebServerExtension {
    void register(StandardContext context);
}