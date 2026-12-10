package com.xml4pharma.usdm2definexml.cdisclibrary;


import org.apache.log4j.Logger;
// Jersey-2 imports
import org.glassfish.jersey.client.*;

import com.xml4pharma.usdmdefinexml.utils.Properties;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.*;

public class BasicCDISCLibraryClient {
	
	static Logger logger = Logger.getLogger("MYLOGGER");
	
	private String base = "https://library.cdisc.org/api";  // the base of the service
	private String apiKey;
	private Client client;
	private String query;  // 2026-09-28
	private Properties props;
	
	private int responseStatus;
	
	public BasicCDISCLibraryClient() {
		props = Properties.getInstance();
		apiKey = props.getApiKey();
		//logger.info("API-key in BasicCDISCLibraryClient = " + apiKey);
		ClientConfig clientConfig = new ClientConfig();
		// see e.g. https://jersey.github.io/documentation/latest/logging_chapter.html for how to add logging
		//clientConfig.property(LoggingFeature.LOGGING_FEATURE_VERBOSITY_CLIENT, LoggingFeature.Verbosity.PAYLOAD_ANY);
		client = ClientBuilder.newClient(clientConfig);
	}
	
	
	/** Returns the scenario fields as XML - uses HATEAOS */
	public String getCDISCLibraryXML(String query) {
		this.query = query;
		WebTarget webTarget = client.target(base).path(query);
		logger.debug("Running query for XML = " + query);
		Invocation.Builder invocationBuilder =  webTarget.request(MediaType.APPLICATION_XML);
		// Response requires javax.annotation-api-1.2.jar, hk2-api-2.5.0-b42.jar, hk2-locator-2.5.0-b42.jar, hk2-utils-2.5.0-b42.jar
		// and javax.inject-1.jar, javax.inject-2.5.0-b42.jar
		// and jersey-media-json-binding.jar
		// from the Jersey-2 library - see https://jersey.github.io/
		//Response response = invocationBuilder.get();
		Response response = invocationBuilder.header("api-key", apiKey).get();
		responseStatus = response.getStatus();
		boolean isSuccess = checkResponseStatus(responseStatus);
		if(isSuccess == false) return null;
		logger.info("HTTP Response Status = " + responseStatus);
		String xml = response.readEntity(String.class);
		return xml;
	}
	
	/** Returns the scenario fields as XML - uses HATEAOS */
	public String getCDISCLibraryJSON(String query) {
		this.query = query;
		WebTarget webTarget = client.target(base).path(query);
		logger.info("Running query for JSON = " + query);
		Invocation.Builder invocationBuilder =  webTarget.request(MediaType.APPLICATION_JSON);
		// Response requires javax.annotation-api-1.2.jar, hk2-api-2.5.0-b42.jar, hk2-locator-2.5.0-b42.jar, hk2-utils-2.5.0-b42.jar
		// and javax.inject-1.jar, javax.inject-2.5.0-b42.jar
		// and jersey-media-json-binding.jar
		// from the Jersey-2 library - see https://jersey.github.io/
		//Response response = invocationBuilder.get();
		Response response = invocationBuilder.header("api-key", apiKey).get();
		responseStatus = response.getStatus();
		boolean isSuccess = checkResponseStatus(responseStatus);
		if(isSuccess == false) return null;
		String xml = response.readEntity(String.class);
		return xml;
	}
	
	private boolean checkResponseStatus(int responseStatus) {
		if(responseStatus == 401) {
			String message = "CDISC-Library: Access denied due to invalid API-key";
			JOptionPane.showMessageDialog(new JFrame(), message, "Error", JOptionPane.ERROR_MESSAGE);
			return false;
		} else if(responseStatus == 404) {
			String message = "<html>CDISC-Library: Requested resource does not exist.<br/>" 
					+ "request string = " + query + "<br/>"
					+ "The system will try to continue anyway."
					+ "</html>";
			JOptionPane.showMessageDialog(new JFrame(), message, "Warning", JOptionPane.WARNING_MESSAGE);
			return false;
		}
		
		return true;
	}


	public int getResponseStatus() {
		return responseStatus;
	}

}
