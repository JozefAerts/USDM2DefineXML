package com.xml4pharma.usdmdefinexml.mappingscripts;

import com.xml4pharma.usdmdefinexml.utils.Properties;

/** class representing a mapping in EasyXSL language */
public class Mapping {
	
	private String mappingDescription;
	private String mappingScript;
	private String methodOID;
	private Properties props;
	
	/** Constructor */
	public Mapping(String methodOID, String mappingScriptDescription, String mappingScript) {
		this.methodOID = methodOID;
		this.mappingDescription = mappingScriptDescription;
		this.mappingScript = mappingScript;
		props = Properties.getInstance();
	}
	
	// Setters and Getters
	public String getMappingDescription() {
		return mappingDescription;
	}
	public void setMappingDescription(String mappingDescription) {
		this.mappingDescription = mappingDescription;
	}
	public String getMappingScript() {
		return mappingScript;
	}
	public void setMappingScript(String mappingScript) {
		this.mappingScript = mappingScript;
	}
	
	/**  Return as XML */
	public String toXML() {
		String xml = "<MethodDef OID=\"" + methodOID + "\" Name=\"method definition\" Type=\"Computation\">";
		if(mappingDescription != null && mappingDescription.length() > 0) {
			xml += "\n<Description>";
			xml += "\n<TranslatedText xml:lang=\"en\">" + mappingDescription + "</TranslatedText>";
			xml += "\n</Description>";
		}
		if(mappingScript != null && mappingScript.length() > 0) {
			xml += "\n<FormalExpression Context=\"SDTM-ETL\">" + mappingScript + "</FormalExpression>";
		}
		xml += "\n</MethodDef>";
		return xml;
	}
	
	

}
