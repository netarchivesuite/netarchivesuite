package dk.netarkivet.restapi;

import dk.netarkivet.common.webinterface.WebServerExtension;
import org.apache.catalina.core.StandardContext;

public class RestApiExtension implements WebServerExtension {
    @Override
    public void register(StandardContext context) {
        RestApiRegistration.register(context);
    }
}