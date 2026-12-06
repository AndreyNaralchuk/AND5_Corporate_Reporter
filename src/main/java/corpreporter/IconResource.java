package corpreporter;

import eu.webtoolkit.jwt.WResource;
import eu.webtoolkit.jwt.servlet.WebRequest;
import eu.webtoolkit.jwt.servlet.WebResponse;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * The icon of the browser tab (favicon.png from the classpath).
 * The servlet is mapped to /*, so a file in the webapp folder would not be served. A JWt resource is.
 */
class IconResource extends WResource {

    private final byte[] data;

    IconResource() {
        super();
        this.data = load();
    }

    private static byte[] load() {
        try (InputStream in = IconResource.class.getClassLoader().getResourceAsStream("favicon.png")) {
            if (in == null) {
                Lu.log("IconResource: favicon.png not found in classpath");
                return new byte[0];
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        } catch (IOException e) {
            Lu.e(e);
            return new byte[0];
        }
    }

    @Override
    protected void handleRequest(final WebRequest request, final WebResponse response) throws IOException {
        response.setContentType("image/png");
        response.setHeader("Content-Length", Integer.toString(data.length));
        response.getOutputStream().write(data);
    }
}
