package com.lemmanet.client;

import org.teavm.jso.JSBody;
import com.lemmanet.client.LemmaNetApp;

public class Utils {
	
	 
	public final static String jsLogPrototype = LemmaNetApp.isProduction ? "(message) => {}" : "console.log(message)";
	
    /**
     * Log to console
     */
    @JSBody(params = "message", script = jsLogPrototype)
    public static native void log(String message);
}
