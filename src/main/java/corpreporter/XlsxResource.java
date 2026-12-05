package corpreporter;

import eu.webtoolkit.jwt.WResource;
import eu.webtoolkit.jwt.servlet.WebRequest;
import eu.webtoolkit.jwt.servlet.WebResponse;

import java.io.IOException;

/** A file in memory that the browser can download. */
class XlsxResource extends WResource {

    private final byte[] data;

    XlsxResource(byte[] data) {
        super();
        this.data = data;
    }

    @Override
    protected void handleRequest(final WebRequest request, final WebResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + getSuggestedFileName() + "\"");
        response.setHeader("Content-Length", Integer.toString(data.length));
        response.getOutputStream().write(data);
    }
}
