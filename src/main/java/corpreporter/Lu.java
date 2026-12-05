package corpreporter;

/** Small log helper. Writes to the console of the servlet container. */
public final class Lu {

    private Lu() {
    }

    public static void log(String message) {
        System.out.println("=== " + message);
    }

    public static void e(Exception ex) {
        log(ex.toString());
        for (StackTraceElement el : ex.getStackTrace()) {
            log("\t" + el);
        }
    }
}
