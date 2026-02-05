package com.lemmanet.client;

import org.teavm.jso.JSBody;

/**
 * Enhanced logging with stack traces and function tracking
 */
public class Logger {
    private static final boolean ENABLE_FUNCTION_TRACING = !LemmaNetApp.isProduction;
    private static final boolean ENABLE_STACK_TRACES = !LemmaNetApp.isProduction;

    /**
     * Log function entry
     */
    public static void enter(String className, String methodName) {
        if (ENABLE_FUNCTION_TRACING) {
            log("→ ENTER: " + className + "." + methodName + "()");
        }
    }

    /**
     * Log function exit
     */
    public static void exit(String className, String methodName) {
        if (ENABLE_FUNCTION_TRACING) {
            log("← EXIT: " + className + "." + methodName + "()");
        }
    }

    /**
     * Log function exit with return value
     */
    public static void exit(String className, String methodName, Object returnValue) {
        if (ENABLE_FUNCTION_TRACING) {
            log("← EXIT: " + className + "." + methodName + "() → " + returnValue);
        }
    }

    /**
     * Log error with stack trace
     */
    public static void error(String className, String methodName, String message) {
        String fullMsg = "ERROR in " + className + "." + methodName + "(): " + message;
        log(fullMsg);

        if (ENABLE_STACK_TRACES) {
            String stackTrace = captureStackTrace();
            log("Stack trace:\n" + stackTrace);
        }
    }

    /**
     * Log error with exception
     */
    public static void error(String className, String methodName, String message, Throwable t) {
        error(className, methodName, message + " | Exception: " + t.getMessage());
    }

    /**
     * Log warning
     */
    public static void warn(String className, String methodName, String message) {
        log("WARN in " + className + "." + methodName + "(): " + message);
    }

    /**
     * Log info message
     */
    public static void info(String className, String methodName, String message) {
        log("INFO: " + className + "." + methodName + "() - " + message);
    }

    /**
     * Log debug message
     */
    public static void debug(String message) {
        if (!LemmaNetApp.isProduction) {
            log("DEBUG: " + message);
        }
    }

    /**
     * Basic log (delegates to JS_Utils)
     */
    private static void log(String message) {
        if (!LemmaNetApp.isProduction) {
            JS_Utils.log(message);
        }
    }

    /**
     * Capture JavaScript stack trace
     */
    @JSBody(script =
        "try {" +
        "  var stack = new Error().stack || '';" +
        "  return stack.toString();" +
        "} catch (e) {" +
        "  return 'Stack trace unavailable';" +
        "}")
    private static native String captureStackTrace();

    /**
     * Create a function tracer for use with try-finally blocks
     */
    public static FunctionTrace trace(String className, String methodName) {
        return new FunctionTrace(className, methodName);
    }

    /**
     * Helper class for automatic enter/exit logging
     */
    public static class FunctionTrace implements AutoCloseable {
        private final String className;
        private final String methodName;

        public FunctionTrace(String className, String methodName) {
            this.className = className;
            this.methodName = methodName;
            enter(className, methodName);
        }

        @Override
        public void close() {
            exit(className, methodName);
        }

        public void exitWith(Object returnValue) {
            exit(className, methodName, returnValue);
        }
    }
}
