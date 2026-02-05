package com.lemmanet.client;

import org.teavm.jso.JSBody;
import com.lemmanet.client.LemmaNetApp;

public class JS_Utils {
	
	 
	public final static String jsLogPrototype = LemmaNetApp.isProduction ? "(message) => {}" : "console.log(message)";
	
    /**
     * Log to console
     */
    @JSBody(params = "message", script = jsLogPrototype)
    public static native void log(String message);

    @JSBody(params = "message", script = "prompt(message)")
    public static native void prompt(String message);

    @JSBody(params = "message", script = ""
        + "const overlay = document.createElement('div');"
        + "overlay.style.cssText = 'position:fixed;top:0;left:0;width:100%;height:100%;background:rgba(0,0,0,0.9);z-index:999999;display:flex;align-items:center;justify-content:center;font-family:system-ui,-apple-system,sans-serif';"
        + "const errorBox = document.createElement('div');"
        + "errorBox.style.cssText = 'background:#fff;padding:40px;border-radius:8px;max-width:500px;text-align:center;box-shadow:0 4px 20px rgba(0,0,0,0.5)';"
        + "errorBox.innerHTML = '<h1 style=\"color:#d32f2f;margin:0 0 20px 0;font-size:24px\">⚠ Fatal Error</h1>'"
        + "+ '<p style=\"color:#333;margin:0 0 30px 0;line-height:1.6\">' + message + '</p>'"
        + "+ '<button onclick=\"location.reload()\" style=\"background:#1976d2;color:#fff;border:none;padding:12px 24px;border-radius:4px;cursor:pointer;font-size:16px;font-weight:500\">Reload Application</button>';"
        + "overlay.appendChild(errorBox);"
        + "document.body.appendChild(overlay);")
    public static native void showFatalError(String message);

    /**
     * Crash gracefully by showing a fatal error overlay and halting execution
     * @param message The error message to display to the user
     * @throws RuntimeException Always throws to halt execution
     */
    public static void crashGracefully(String message) {
        log("FATAL ERROR: " + message);
        showFatalError(message);
        throw new RuntimeException("FATAL: " + message);
    }
}
