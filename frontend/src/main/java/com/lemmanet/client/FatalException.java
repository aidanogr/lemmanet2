package com.lemmanet.client;

public class FatalException extends Exception {
	public String userPromptMessage;
	
	public FatalException() {
		super();
	}
	
	public FatalException(String userPromptMessage) {
		this.userPromptMessage = userPromptMessage;
	}
	
}
