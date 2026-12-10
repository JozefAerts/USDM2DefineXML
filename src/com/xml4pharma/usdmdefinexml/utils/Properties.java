package com.xml4pharma.usdmdefinexml.utils;

import java.io.*;
import java.util.HashMap;

import org.apache.log4j.Logger;

 

/**
 * The class containing the overall properties and setting for the program,
 * i.e. language choice, whether the langage choice has been fixed, 
 * last used directory for ODM file, define.xml file, clinical data file, XSLT result file, 
 * and SQL file and many many more.
 * 
 * @author Jozef Aerts - XML4Pharma
 */

// 10.10.2013 - Major redesign: implement Singleton design pattern
public class Properties {
	
	private File propertiesFile;  // TODO: read from file using PropertiesReader
	private static Properties instance = null;
	
	/** Singleton get instance */
	public static Properties getInstance() {
		if(instance == null) {
			if(instance == null) instance = new Properties();
		}
		return instance;
	}
	
	private String apiKey = null;
	private String logfilePath;
	private String logLevel;
	private File logFile;
	private String sdtmigVersion = "3-4";
	private String sdtmctVersion = "2026-03-27";
	// 2026-09-30
	private String ctStandardPrefix = "STD.CT.";
	private String sdtmigStandardPrefix = "STD.SDTMIG.";
	private String itemOIDPrefix = "IT.";  // default prefix for OID (ItemDef) and ItemOID (ItemRef)
	private String lastUsedInputDirectory = null;  // 2026-10-15
	// some stuff needed at several places
	private String studyId;  // the study identifier
	
	// Specific for SDTM-ETL mappings addition
	private boolean generateSDTMETLMappingScripts = true;
	
	//
	private HashMap<String,String> sdtmDomainDefClassMap;  // HashMap for SDTM class assignment in the define.xml

	public String getLogfilePath() {
		return logfilePath;
	}
	public void setLogfilePath(String logfilePath) {
		this.logfilePath = logfilePath;
	}
	public String getLogLevel() {
		return logLevel;
	}
	public void setLogLevel(String logLevel) {
		this.logLevel = logLevel;
	}
	public File getLogFile() {
		return logFile;
	}
	public void setLogFile(File logFile) {
		this.logFile = logFile;
	}
	public String getApiKey() {
		return apiKey;
	}
	public void setApiKey(String apiKey) {
		this.apiKey = apiKey;
		//System.out.println("API-key set = " + apiKey);
	}
	public HashMap<String, String> getSdtmDomainDefClassMap() {
		return sdtmDomainDefClassMap;
	}
	public void setSdtmDomainDefClassMap(HashMap<String, String> sdtmDomainDefClassMap) {
		this.sdtmDomainDefClassMap = sdtmDomainDefClassMap;
	}
	public String getSdtmigVersion() {
		return sdtmigVersion;
	}
	public void setSdtmigVersion(String sdtmigVersion) {
		this.sdtmigVersion = sdtmigVersion;
	}
	public String getSdtmctVersion() {
		return sdtmctVersion;
	}
	public void setSdtmctVersion(String sdtmctVersion) {
		this.sdtmctVersion = sdtmctVersion;
	}
	public String getCtStandardPrefix() {
		return ctStandardPrefix;
	}
	public void setCtStandardPrefix(String ctStandardPrefix) {
		this.ctStandardPrefix = ctStandardPrefix;
	}
	public String getSdtmigStandardPrefix() {
		return sdtmigStandardPrefix;
	}
	public void setSdtmigStandardPrefix(String sdtmigStandardPrefix) {
		this.sdtmigStandardPrefix = sdtmigStandardPrefix;
	}
	public String getLastUsedInputDirectory() {
		return lastUsedInputDirectory;
	}
	public void setLastUsedInputDirectory(String lastUsedInputDirectory) {
		this.lastUsedInputDirectory = lastUsedInputDirectory;
	}
	public String getStudyId() {
		return studyId;
	}
	public void setStudyId(String studyId) {
		this.studyId = studyId;
	}
	public boolean isGenerateSDTMETLMappingScripts() {
		return generateSDTMETLMappingScripts;
	}
	public void setGenerateSDTMETLMappingScripts(boolean generateSDTMETLMappingScripts) {
		this.generateSDTMETLMappingScripts = generateSDTMETLMappingScripts;
	}
	public String getItemOIDPrefix() {
		return itemOIDPrefix;
	}
	public void setItemOIDPrefix(String itemOIDPrefix) {
		this.itemOIDPrefix = itemOIDPrefix;
	}
	

}