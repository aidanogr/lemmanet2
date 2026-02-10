package com.lemmanet.client;

import org.teavm.jso.JSBody;

/**
 * Enhanced logging with stack traces and function tracking
 */
public class Logger {
    private static final boolean IS_TEST_ENV = isTestEnvironment();
    private static final boolean ENABLE_FUNCTION_TRACING = !IS_TEST_ENV && !LemmaNetApp.isProduction;
    private static final boolean ENABLE_STACK_TRACES = !IS_TEST_ENV && !LemmaNetApp.isProduction;

    /**
     * Check if we're running JUnit
     */
    private static boolean isTestEnvironment() {
        try {
            // Check if JUnit is on the classpath
            Class.forName("org.junit.jupiter.api.Test");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /**
     * Log entering a function
     */
    public static void enter(String className, String methodName) {
        if (ENABLE_FUNCTION_TRACING) {
            log("→ ENTER: " + className + "." + methodName + "()");
        }
    }

    /**
     * Log exiting a function 
     */
    public static void exit(String className, String methodName) {
        if (ENABLE_FUNCTION_TRACING) {
            log("← EXIT: " + className + "." + methodName + "()");
        }
    }

    /**
     * Log exiting a function with return value 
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
            String stackTrace = IS_TEST_ENV ? getJavaTestStackTrace() : getJavascriptStackTrace();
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
     * Logs either java stack trace or js stack trace depending on environment
     */
    private static void log(String message) {
        if (IS_TEST_ENV) {
            // In test environment, use System.out instead of JS
            System.out.println("[TEST] " + message);
        } else if (!LemmaNetApp.isProduction) {
            JS_Utils.log(message);
        }
    }

    @JSBody(script =
        "try {" +
        "  var stack = new Error().stack || '';" +
        "  return stack.toString();" +
        "} catch (e) {" +
        "  return 'Stack trace unavailable';" +
        "}")
    private static native String getJavascriptStackTrace();

    /**
     * Stack trace in test (JUnit) environment.
     * ASSERTS IS_TEST_ENV
     */
    private static String getJavaTestStackTrace() {
    	assert(IS_TEST_ENV);
		StringBuilder sb = new StringBuilder();
		StackTraceElement[] elements = Thread.currentThread().getStackTrace();
		for (int i = 0; i < Math.min(10, elements.length); i++) {
			sb.append("  at ").append(elements[i].toString()).append("\n");
		}
		return sb.toString();
    }


}
