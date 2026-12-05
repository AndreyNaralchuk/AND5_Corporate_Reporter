package corpreporter;

import eu.webtoolkit.jwt.WApplication;
import eu.webtoolkit.jwt.WEnvironment;
import eu.webtoolkit.jwt.WtServlet;

/** Servlet entry point. JWt creates one CorpReporterApplication for each browser session. */
public class CorpReporterMain extends WtServlet {
    private static final long serialVersionUID = 1L;

    public CorpReporterMain() {
        super();
        Lu.log("CorpReporterMain.CorpReporterMain");
    }

    @Override
    public WApplication createApplication(WEnvironment env) {
        Lu.log("CorpReporterMain.createApplication");
        return new CorpReporterApplication(env);
    }
}
