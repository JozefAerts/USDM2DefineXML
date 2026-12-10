package com.xml4pharma.usdmdefinexml.usdmreaders;

import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import org.apache.log4j.Logger;

import com.jayway.jsonpath.JsonPath;
import com.xml4pharma.usdm2definexml.cdisclibrary.BasicCDISCLibraryClient;
import com.xml4pharma.usdmdefinexml.define.CodeList;
import com.xml4pharma.usdmdefinexml.define.Domain2DefineXMLCDISCLibrary;
import com.xml4pharma.usdmdefinexml.define.TestCDTestCodeList;
import com.xml4pharma.usdmdefinexml.define.TestCDTestCodeList.EnumeratedItem;
import com.xml4pharma.usdmdefinexml.define.ValueListItemDef;
//import com.xml4pharma.usdmdefinexml.define.CodeList;
//import com.xml4pharma.usdmdefinexml.define.ValueListItemDef;
import com.xml4pharma.usdmdefinexml.define.ValueSet;
import com.xml4pharma.usdmdefinexml.define.WhereClause;
import com.xml4pharma.usdmdefinexml.mappingscripts.Mapping;
import com.xml4pharma.usdmdefinexml.mappingscripts.MappingScriptGenerator;
//import com.xml4pharma.usdmdefinexml.define.WhereClause;
import com.xml4pharma.usdmdefinexml.utils.LogAppender;
import com.xml4pharma.usdmdefinexml.utils.Properties;

/** A class retrieving the Activities from the USDM file */
public class USDMActivitiesReader {
	
	static Logger logger = Logger.getLogger("MYLOGGER");
	Properties props;
	
	private File usdmFile;
	private File defineXMLFile;
	private String jsonPath;
	// needed for CodeList generation from CDISC Library responses
	private TransformerFactory transformerFactory = TransformerFactory.newInstance();
    private Transformer transformer = null;
	
	// TODO: replace by reading from file!
	// We initialize the BasicCDISCLibraryClient only once
	private BasicCDISCLibraryClient cdiscLibraryClient = new BasicCDISCLibraryClient();
	
	// getting all WhereClauses, ValueList-ItemDefs, (subset) CodeLists
	// REMARK that we still need to assemble the ValueListDefs/ItemRefs itself from the combinations
	private ArrayList<WhereClause> whereClausesOverall = new ArrayList<WhereClause>();
	private ArrayList<ValueListItemDef> valueListItemDefs = new ArrayList<ValueListItemDef>();
	private ArrayList<CodeList> valueListCodeListsOverall = new ArrayList<CodeList>();
	private ArrayList<String> distinctSDTMDomains = new ArrayList<String>();
	private ArrayList<String> distinctVariablesForValueList = new ArrayList<String>();
	private HashMap<String,String> sdtmDomainDefClassMap = new HashMap<String,String>(); 
	private HashMap<String,TestCDTestCodeList> testcdTestCodeListMap = new HashMap<String,TestCDTestCodeList>(); 
	private ArrayList<String> templateCodeListOIDs = new ArrayList<String>();  // 2026-09-22
	private HashMap<String, ArrayList<String>> valueListCases = new HashMap<String, ArrayList<String>>();
	private ArrayList<String> regularCodeListsXML = new ArrayList<String>();
	// 2026-10-02: attempt to reduce the number of whereclauses, 
	private HashMap<String,String> whereClauseReplacementMap = new HashMap<String,String>();
	// 2026-10-19: mappings for SDTM-ETL
	private HashMap<String,Mapping> variableMappingMap = new HashMap<String,Mapping>();
	
	
	
	public USDMActivitiesReader(File usdmFile) {
		this.usdmFile = usdmFile;
		// new mechanism for logger appender
		props = Properties.getInstance();
	}
	
	/** Retrieves the USDM Activities */
	// TODO? Should this return an ArrayList?
	public void retrieveUSDMInformation() {
		// We need to obtain Study/OID, StudyName, StudyDescription, ProtocolName
		// These than go into "Study/GlobalVariables"
		
		String studyOID = "TODO";
		String studyName = "TODO";
		String studyDescription = "TODO";
		String protocolName = "TODO";
		try {
			jsonPath = "$.study.id";
			studyOID = (String)JsonPath.read(usdmFile,jsonPath);
			jsonPath = "$.study.name";
			studyName = (String)JsonPath.read(usdmFile,jsonPath);
			// Use "name" instead of "id" for the study identifier
			if(studyOID == null || studyOID.trim().length() == 0) {
				if(studyName != null) studyOID = studyName;
			}
			logger.debug("Setting props.studyId = " + studyOID);
			props.setStudyId(studyOID);
			jsonPath = "$.study.description";
			studyDescription = (String)JsonPath.read(usdmFile,jsonPath);
			protocolName = studyName;  // or can it be retrieved from the USDM?
		} catch (IOException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		String studyHeader = "<Study OID=\"" + studyOID + "\" >";
		studyHeader += "\n" + "<GlobalVariables>";
		studyHeader += "\n" + "<StudyName>" + studyName + "</StudyName>";
		studyHeader += "\n" + "<StudyDescription>" + studyDescription + "</StudyDescription>";
		studyHeader += "\n" + "<ProtocolName>" + protocolName + "</ProtocolName>";
		studyHeader += "\n" + "</GlobalVariables>";
		// get the study activities
		logger.info("Starting retrieving activities from USDM file = " + usdmFile.getAbsolutePath());
		// TODO: should we take the "last" version?
		jsonPath = "$.study.versions[0].studyDesigns[0].activities";
		List<Object> activities = null;
		try {
			activities = JsonPath.read(usdmFile, jsonPath);
			// System.out.println("activities = " + activities);
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		logger.info("# activities = " + activities.size());
		// also already create a HashMap for the BCs
		// this will make lookup easier and faster
		jsonPath = "$.study.versions[0].biomedicalConcepts";
		List<Map<String, Object>> biomedicalConcepts = null;
		try {
			biomedicalConcepts= JsonPath.read(usdmFile, jsonPath);
		} catch (Exception e) {
			e.printStackTrace();
		}
		//System.out.println("biomedicalConcepts = " + biomedicalConcepts);
		Map<String, Map<String, Object>> bcById = new HashMap<>();
		for (Map<String, Object> bc : biomedicalConcepts) {
		    String id = (String) bc.get("id");
		    logger.info("found BC = " + id);
		    bcById.put(id, bc);
		}
		// iterate over the activities
		if(activities != null) {
			for (Object activity : activities) {
			    Map<String, Object> activityMap = (Map<String, Object>) activity;
			    String id = (String) activityMap.get("id");
			    String label = (String) activityMap.get("label");
			    String description = (String) activityMap.get("description");
			    logger.info("Activity id = " + id + " - label = " + label + " - description = " + description);
			    List<String> bcIds = (List<String>) activityMap.get("biomedicalConceptIds");
			    if (bcIds != null) {
			        for (String bcId : bcIds) {
			            Map<String, Object> bc = bcById.get(bcId);
			            if (bc != null) {
			                logger.info("Biomedical Concept: " + bc.get("id") + " / " + bc.get("name"));
			                // we also want the reference to the CDISC-library
			                String referenceCDISCLibrary = (String) bc.get("reference");
			                logger.info("Biomedical Concept reference = " + referenceCDISCLibrary);
			                // get the extension attributes, as these may contain a reference to an SDTM Dataset Specialization
			                List<Map<String, Object>> extensionAttributes = null;
			                try {
			                	extensionAttributes = (List<Map<String, Object>>) bc.get("extensionAttributes");
			                } catch (Exception e) {
			                	e.printStackTrace();
			                }
			                String sdtmDatasetSpecializationReference = null; // 2026-10-14
			                logger.debug("extensionAttributes = " + extensionAttributes);
			                if(extensionAttributes != null && extensionAttributes.size() > 0) {  
			                	// ATTENTION! There can be more than 1 SDTM Dataset Specialization!
			                	for(Map<String, Object> extensionAttribute : extensionAttributes) {
			                		// System.out.println("extensionAttribute = " + extensionAttribute);
			                		String url = (String)extensionAttribute.get("url");
			                		if(url.equals("http://www.cdisc.org/usdm/extensions/specializations/sdtm")) {
			                			// it is an SDTM dataset specialization
			                			//String valueString = (String)extensionAttribute.get("valueString");
			                			sdtmDatasetSpecializationReference = (String)extensionAttribute.get("valueString");
			                			logger.info("sdtmDatasetSpecializationReference = " + sdtmDatasetSpecializationReference);
			                			// "/cosmos/v2" must be added
			                			//if(sdtmDatasetSpecializationReference.startsWith("/cosmos/v2") == false) sdtmDatasetSpecializationReference = "/cosmos/v2" + sdtmDatasetSpecializationReference;
			                			/* String cdiscLibraryResponseJSON = cdiscLibraryClient.getCDISCLibraryJSON(sdtmDatasetSpecializationReference);
			                			if(cdiscLibraryResponseJSON == null) return;
			                			logger.info("cdiscLibraryResponseJSON = " + cdiscLibraryResponseJSON);
			                			ValueSet valueSet = new ValueSet(cdiscLibraryResponseJSON);
			                			valueSet.setSdtmDomainDefClassMap(sdtmDomainDefClassMap);  // 2026-09-21: will be filled
			                			valueSet.setTestcdTestCodeListMap(testcdTestCodeListMap);  // 2026-09-22: will be filled
			                			valueSet.setValueListCases(valueListCases);  // 2026-09-23: will be filled
			                			valueSet.setWhereClausesOverall(whereClausesOverall);  // 2026-10-02: for checking earlier generated WhereClauses
			                			valueSet.setWhereClauseReplacementMap(whereClauseReplacementMap);  // 2026-10-02: for reducing the number of WhereClauses
			                			valueSet.setValueListCodeListsOverall(valueListCodeListsOverall);  // 2026-10-13: will be filled
			                			valueSet.treatDatasetSpecialization();
			                			ArrayList<String> distinctSDTMDomainsFromValueSet = valueSet.getDistinctSDTMDomains();
			                			for(String s : distinctSDTMDomainsFromValueSet) {
			                				if(distinctSDTMDomains.contains(s) == false) distinctSDTMDomains.add(s);
			                			}
			                			ArrayList<String> distinctVariablesForValueListFromValueSet = valueSet.getDistinctVariablesForValueList();
			                			for(String s : distinctVariablesForValueListFromValueSet) {
			                				if(distinctVariablesForValueList.contains(s) == false) distinctVariablesForValueList.add(s);
			                			}
			                			// when all Dataset Specializations are done, 
			                			// for(WhereClause wc : valueSet.getWhereClauses()) whereClausesOverall.add(wc);  // 2026-10-02: updated from within class ValueSet
			                			for(ValueListItemDef itemDef : valueSet.getValueListItemDefs()) valueListItemDefs.add(itemDef);
			                			//for(CodeList cl : valueSet.getValueListCodeLists()) valueListCodeLists.add(cl); */
			                		}
			                	}
			                } else if (referenceCDISCLibrary.startsWith("/mdr/specializations/sdtm")) {
			                	// 2026-10-14: there is a direct href to a dataset specialization
			                	sdtmDatasetSpecializationReference = referenceCDISCLibrary;
			                }
			                // 2026-10-14: moved from higher up
			                if(sdtmDatasetSpecializationReference != null) {
			                	if(sdtmDatasetSpecializationReference.startsWith("/cosmos/v2") == false) sdtmDatasetSpecializationReference = "/cosmos/v2" + sdtmDatasetSpecializationReference;
			                	String cdiscLibraryResponseJSON = cdiscLibraryClient.getCDISCLibraryJSON(sdtmDatasetSpecializationReference);
	                			if(cdiscLibraryResponseJSON == null) return;
	                			logger.info("cdiscLibraryResponseJSON = " + cdiscLibraryResponseJSON);
	                			ValueSet valueSet = new ValueSet(cdiscLibraryResponseJSON);
	                			valueSet.setSdtmDomainDefClassMap(sdtmDomainDefClassMap);  // 2026-09-21: will be filled
	                			valueSet.setTestcdTestCodeListMap(testcdTestCodeListMap);  // 2026-09-22: will be filled
	                			valueSet.setValueListCases(valueListCases);  // 2026-09-23: will be filled
	                			valueSet.setWhereClausesOverall(whereClausesOverall);  // 2026-10-02: for checking earlier generated WhereClauses
	                			valueSet.setWhereClauseReplacementMap(whereClauseReplacementMap);  // 2026-10-02: for reducing the number of WhereClauses
	                			valueSet.setValueListCodeListsOverall(valueListCodeListsOverall);  // 2026-10-13: will be filled
	                			valueSet.treatDatasetSpecialization();
	                			ArrayList<String> distinctSDTMDomainsFromValueSet = valueSet.getDistinctSDTMDomains();
	                			for(String s : distinctSDTMDomainsFromValueSet) {
	                				if(distinctSDTMDomains.contains(s) == false) distinctSDTMDomains.add(s);
	                			}
	                			ArrayList<String> distinctVariablesForValueListFromValueSet = valueSet.getDistinctVariablesForValueList();
	                			for(String s : distinctVariablesForValueListFromValueSet) {
	                				if(distinctVariablesForValueList.contains(s) == false) distinctVariablesForValueList.add(s);
	                			}
	                			// when all Dataset Specializations are done, 
	                			// for(WhereClause wc : valueSet.getWhereClauses()) whereClausesOverall.add(wc);  // 2026-10-02: updated from within class ValueSet
	                			for(ValueListItemDef itemDef : valueSet.getValueListItemDefs()) valueListItemDefs.add(itemDef);
	                			//for(CodeList cl : valueSet.getValueListCodeLists()) valueListCodeLists.add(cl); */
			                }
			                
			                // within each biomedicalConcept, there is a list of "properties",
			                // which essentially describe the SDTM implementation (but only for a small part)
			                List<Map<String, Object>> properties = null;
			                try {
			                	properties = (List<Map<String, Object>>) bc.get("properties");
			                } catch (Exception e) {
			                	e.printStackTrace();
			                }
			                if(properties != null ) {
			                	for (Map<String, Object> property : properties) {
			                	    String propertyId   = (String) property.get("id");
			                	    String propertyName = (String) property.get("name");
			                	    Boolean isRequiredProperty = (Boolean) property.get("isRequired");
			                	    Boolean isEnabledProperty = (Boolean) property.get("isEnabled");
			                	    String dataType = (String)property.get("datatype");
			                	    logger.info("Property ID: " + propertyId);
			                	    logger.info("Property name: " + propertyName);
			                	    logger.info("datatype = " + dataType);
			                	    // get the list of allowed values (as Objects)
			                	    List<Map<String, Object>> responseCodes = null;
			                	    try {
			                	    	responseCodes = (List<Map<String, Object>>) property.get("responseCodes");
					                } catch (Exception e) {
					                	e.printStackTrace();
					                }
			                	    if(responseCodes != null && responseCodes.size() > 0) {
			                	    	logger.info("# of response codes = " + responseCodes.size());
			                	    	for (Map<String, Object> responseCode : responseCodes) {
			                	    		String responseCodeName = (String) responseCode.get("name");
			                	    		String responseLabel = (String) responseCode.get("label");
			                	    		Map<String, Object> code = (Map<String, Object>) responseCode.get("code");
		                	    			if ("http://www.cdisc.org".equals(code.get("codeSystem"))) {
		                	    				String codeValue = (String) code.get("code");
		                	    				logger.info("codeValue = " + codeValue);
		                	    			}
			                	    	}
			                	    }
			                	    //System.out.println("responseCodes = " + responseCodes);
			                	}
			                }
			            }
			        }
			    }
			}
	    }  // end of test whether there were any activities
		logger.info("# of WhereClauses generated = " + whereClausesOverall.size());
		logger.info("# of ValueList-ItemDefs generated = " + valueListItemDefs.size());
		logger.info("# of ValueList codeLists generated = " + valueListCodeListsOverall.size());
		
		
		logger.info("Distinct SDTM domains = " + distinctSDTMDomains);
		logger.info("Distinct SDTM variables that need a ValueList = " + distinctVariablesForValueList);
		logger.info("SDTM classes for domains = ");
		for (String s : distinctSDTMDomains) {
			logger.info("domain = " + s + " - SDTM class = " + sdtmDomainDefClassMap.get(s));
		}
		// 2026-09-22
		logger.info("testcdTestCodeListMap = " + testcdTestCodeListMap);
		logger.info("# of entries in testcdTestCodeListMap = " + testcdTestCodeListMap.size());
		for (Map.Entry<String, TestCDTestCodeList> entry : testcdTestCodeListMap.entrySet()) {
			String testCDTestVariable = entry.getKey();
			TestCDTestCodeList ttCodeList = entry.getValue();
			String xml = ttCodeList.toXML();
			logger.info("CodeList content for variable = " + testCDTestVariable + " = \n" + xml);
		}
		// now generating the "template" define.xml for the datasets retrieved from the USDM
		// we do not add ANY other datasets/domains at this moment
		ArrayList<String> templateDefineXMLDatasets = new ArrayList<String>();
		// moved outside the loop 2026-10-14
		Domain2DefineXMLCDISCLibrary domain2DefineXML = new Domain2DefineXMLCDISCLibrary();
		domain2DefineXML.setSdtmDomainDefClassMap(sdtmDomainDefClassMap);
		domain2DefineXML.setDistinctVariablesForValueList(distinctVariablesForValueList);
		for(String sdtmDomain : distinctSDTMDomains) {
			/* Domain2DefineXMLCDISCLibrary domain2DefineXML = new Domain2DefineXMLCDISCLibrary();
			domain2DefineXML.setSdtmDomainDefClassMap(sdtmDomainDefClassMap);
			domain2DefineXML.setDistinctVariablesForValueList(distinctVariablesForValueList); */
			// TODO: do the same for which a subset codelist was generated
			String templateDomainXML = domain2DefineXML.domainToDefineXML(sdtmDomain);
			if(templateDomainXML != null) templateDefineXMLDatasets.add(templateDomainXML);
			// we also want to get the referenced CodeList-OIDs
			for(String codeListOID : domain2DefineXML.getTemplateCodeListOIDs()) {
				logger.debug("Checking to add templateCodeListOID = " + codeListOID);
				if(codeListOID.endsWith(".SUBSET")) continue;  // 2026-09-29: WHY is this needed?
				if(templateCodeListOIDs.contains(codeListOID) == false) templateCodeListOIDs.add(codeListOID);
			}
		}
		logger.info("templateCodeListOIDs = " + templateCodeListOIDs);
		// Generate FULL codelists, except when we have one defined as a subset already for the variable level
		// TODO: skip the NCI codes for which we do already have a Variable-level codelist
		try {
			transformer = transformerFactory.newTransformer(new StreamSource("xslt/CDISCLibraryToCodeList.xsl"));
		} catch (TransformerConfigurationException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
		transformer.setOutputProperty(OutputKeys.INDENT, "yes");
		if(props.getSdtmctVersion() != null && props.getSdtmctVersion().length() > 0) {
			transformer.setParameter("CTVERSION", props.getCtStandardPrefix() + props.getSdtmctVersion());
		}
		for(String codeListOID : templateCodeListOIDs) {
			String codeListNCICode = null;
			logger.info("Looking for CodeList with OID = " + codeListOID);
			if(codeListOID.startsWith("CL.")) {
				String[] codeListOIDParts = codeListOID.split("\\.");
				codeListNCICode = codeListOIDParts[1];
				logger.info("Will now query the CDISC Library for XML for CodeList with NCI code = " + codeListNCICode);
				// set up the query for the CDISC-Library
				String query = "/mdr/ct/packages/sdtmct-" + props.getSdtmctVersion() + "/codelists/" + codeListNCICode;
				logger.info("Query = " + query);
				String cdiscCodeListXML = cdiscLibraryClient.getCDISCLibraryXML(query); 
				logger.info("cdiscCodeListXML = " + cdiscCodeListXML);
				// We use XSLT to transform this to ODM-XML?
				// If the query failed however, e.g. for RACE in newer versions of the CDISC-CT
				// we of course skip the transformation
				if(cdiscCodeListXML != null) {
					StringWriter sw = new StringWriter();
					try {
						transformer.transform(new StreamSource(new StringReader(cdiscCodeListXML)), new StreamResult(sw));
						String codeListXML = sw.toString();
						logger.info("define.xml CodeList-XML = \n" + codeListXML);
						regularCodeListsXML.add(codeListXML);
					} catch (TransformerException e) {
						// TODO Auto-generated catch block
						logger.error("parsing error in transforming cdiscCodeListXML = \n" + cdiscCodeListXML);
						e.printStackTrace();
					}
				}
			}
		}
		
		
		
		////////////////////////////////////////////////////////////////////
		// Write everything to file - the order will NOT be correct though
		////////////////////////////////////////////////////////////////////
		if(defineXMLFile == null) {
			String outFileLocation = usdmFile.getAbsolutePath().replace(".json", "");
			outFileLocation = outFileLocation + "_define.xml";
			defineXMLFile = new File(outFileLocation);
		}
		/* String xmlHeader = "<MetaDataVersion OID=\"" + "MV." + studyOID + "\" " 
				+ "xmlns=\"http://www.cdisc.org/ns/odm/v1.3\" "
				+ "xmlns:def=\"http://www.cdisc.org/ns/def/v2.1\" "
				+ "xmlns:xlink=\"http://www.w3.org/1999/xlink\">"; */
		String xmlHeader = "<ODM " 
				+ "xmlns=\"http://www.cdisc.org/ns/odm/v1.3\" "
				+ "xmlns:def=\"http://www.cdisc.org/ns/def/v2.1\" "
				+ "xmlns:xlink=\"http://www.w3.org/1999/xlink\" FileType=\"Snapshot\" FileOID=\"define_" + studyOID 
				+ "\" CreationDateTime=\"" + getCreationDateTime() + "\" def:Context=\"Other\">";
		// add the Study-OID
		xmlHeader += "\n" + studyHeader;
		logger.info("Starting writing to output");
		logger.info("Starting writing to output");
		xmlHeader += "<MetaDataVersion OID=\"" + "MV." + studyOID + "\" "
				+ "Name=\"Data Definitions generated from USDM file " + usdmFile.getName() + "\" def:DefineVersion=\"2.1.0\" >";
		// 2026-09-30: def:Standards
		String defStandardsHeader = "<def:Standards>\n";
		// SDTMIG version
		defStandardsHeader += "<def:Standard OID=\"" + props.getSdtmigStandardPrefix() + props.getSdtmigVersion() + "\" "
				+ "Name=\"SDTMIG\" Type=\"IG\" Version=\"" + props.getSdtmigVersion().replace("-", ".") + "\" "
				+ "Status=\"Final\" />";
		// CDISC-CT version
		defStandardsHeader += "<def:Standard OID=\"" + props.getCtStandardPrefix() + props.getSdtmctVersion() + "\" "
				+ "Name=\"CDISC/NCI\" Type=\"IG\" PublishingSet=\"SDTM\" Version=\"" + props.getSdtmctVersion() + "\" "
				+ "Status=\"Final\" />";
		// and closing
		defStandardsHeader += "</def:Standards>\n";
		// 2026-10-14: We will first write to a temporary file, as we still want to reorganize it using XSLT
		BufferedWriter bw = null;
		File tempFile = new File("temp/temp_define.xml");
		try {
			//bw = new BufferedWriter(new FileWriter(defineXMLFile));
			bw = new BufferedWriter(new FileWriter(tempFile));
			bw.write(xmlHeader);
			bw.write("<!-- Standards -->\n");
			bw.write(defStandardsHeader);
			bw.write("<!-- WhereClauses -->\n");
			for(WhereClause wc : whereClausesOverall) bw.write(wc.toXML());
			bw.write("<!-- ValueList ItemDefs -->\n");
			for(ValueListItemDef itemDef : valueListItemDefs) bw.write(itemDef.toXML());
			bw.write("<!-- ValueList CodeLists -->\n");
			for(CodeList cl : valueListCodeListsOverall) bw.write(cl.toXML());
			// 2026-10-19: add "MethodOID" on ItemRefs where applicable
			// later, we can make a HashMap<String itemOID, String methodDef>
			if(props.isGenerateSDTMETLMappingScripts() == true) {
				int index = 0;
				for(String templateDomainXML : templateDefineXMLDatasets) {
					MappingScriptGenerator mappingScriptGenerator = new MappingScriptGenerator(templateDomainXML);
					mappingScriptGenerator.setVariableMappingMap(variableMappingMap);
					templateDefineXMLDatasets.set(index, mappingScriptGenerator.getUpdatedTemplateDomainXML());
					index++;
				}
			}
			// 2026-09-21
			bw.write("<!-- Domain ItemGroups retrieved from the CDISC-Library -->\n");
			for(String templateDomainXML : templateDefineXMLDatasets) {
				templateDomainXML = templateDomainXML.replace("<ValueListRef", "<def:ValueListRef");
				logger.debug("templateDomainXML = \n" + templateDomainXML);
				bw.write(templateDomainXML);
			}
			bw.write("<!-- TESTCD/TEST and subset codelists -->\n");
			for (Entry<String, TestCDTestCodeList> entry : testcdTestCodeListMap.entrySet()) {
	            String key = entry.getKey(); 
	            logger.info("Adding TestCDTest codelist for = " + key);
	            bw.write("<CodeList OID=\"" + "CL." + key + ".SUBSET\" Name=\"Subset codelist generated from USDM study design for variable " + key + "\" " 
	            		+ "DataType=\"text\" "
	            		+ "def:StandardOID=\"" + props.getSdtmigStandardPrefix() + props.getSdtmctVersion() + "\" >");  
	            TestCDTestCodeList cl = entry.getValue();
	            bw.write(cl.toXML());
	            bw.write("</CodeList>");
	        }
			// 2026-09-23: "regular" codelists from the CDISC-Library
			for(String cl : regularCodeListsXML) bw.write(cl);
			// 2026-09-23: still testing ...
			for (Entry<String, ArrayList<String>> entry : valueListCases.entrySet()) {
				String variable = entry.getKey();
				ArrayList<String> cases = entry.getValue();
				// and generate a ValueList with ItemRefs from it. TODO: add the WhereClauses
				String valueListDef = generateValueListDef(variable, cases);
				bw.write(valueListDef);
			}
			// 2026-10-19: case of addition of SDTM-ETL mapping scripts: add MethodDef elements
			if(props.isGenerateSDTMETLMappingScripts() == true) {
				int numDistinctMappings = variableMappingMap.size();
				logger.info("# of distinct mappings generated = " + numDistinctMappings);
				// add the MethodDef elements
				for(Mapping m : variableMappingMap.values()) {
					bw.write(m.toXML());
					logger.debug("Method XML = " + m.toXML());
				} 
			}
			
			// close the elements
			bw.write("</MetaDataVersion>");
			bw.write("</Study>");
			bw.write("</ODM>");
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			if(bw != null) {
				try {
					bw.flush();
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
		}
		
		
		// 2026-10-14: now reorganize the define.xml such that the order of MetaDataVersion child elements is correct
		File reorganizeDefineXSLTFile = new File("xslt/reorganize_define.xsl");
		TransformerFactory factory = TransformerFactory.newInstance();
        // Transform the XML document
        try {
        	Transformer transformer = factory.newTransformer(new StreamSource(reorganizeDefineXSLTFile));
			transformer.transform(
			        new StreamSource(tempFile),
			        new StreamResult(defineXMLFile));
			logger.info("Define.xml file reorganized using XSLT and written to: " + defineXMLFile.getAbsolutePath());
		} catch (TransformerException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		
		logger.info("Finished writing to file = " + defineXMLFile.getAbsolutePath() + " - size = " + defineXMLFile.length());
	} 
	
	// private methods
	
	/** Returns the current date/time in ISO-8601 format without timezone */
	private String getCreationDateTime() {
		return LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
	}
	
	private String generateValueListDef(String variable, ArrayList<String> cases) {
		String xml = "<def:ValueListDef OID=\"" + "VL." + variable + "\">" + "\n";
		for(String vlmCase :cases) {
			xml += "<ItemRef ItemOID=\"" + props.getItemOIDPrefix() + variable + "." + vlmCase + "\" Mandatory=\"No\" >" + "\n";
			// 2026-10-02: TODO: this is not correct anymore when we avoid duplicate WhereClauses
			String whereClauseOID = "WC." + variable + "." + vlmCase;
			// check whether the WhereClauseOID has been registered, or that it has been replaced by one with the identical content
			boolean isExistingWhereClauseOID = false;
			for(WhereClause wc : whereClausesOverall) {
				if(wc.getWhereClauseOID().equals(whereClauseOID)) {
					isExistingWhereClauseOID = true;
					break;
				}
			}
			// It looks as there WhereClause has been replace
			if(isExistingWhereClauseOID == false) {
				logger.info("Looking for replacement of WhereClauseOID = " + whereClauseOID);
				String newWhereClauseOID = whereClauseReplacementMap.get(whereClauseOID);
				logger.info("Replacement = " + newWhereClauseOID);
				if(newWhereClauseOID != null) whereClauseOID = newWhereClauseOID;
			}
			xml += "<def:WhereClauseRef WhereClauseOID=\"" + whereClauseOID + "\" />" + "\n";
			xml += "</ItemRef>";
		}
		xml += "</def:ValueListDef>";
		// 
		return xml;
	}
	
	/** Sets the define.xml file to be written to */
	public void setDefineXMLFile(File defineXMLFile) {
		this.defineXMLFile = defineXMLFile;
	}

	public static void main(String[] args) {
		LogAppender appender = new LogAppender(logger);
		appender.createLogAppendersIfNeeded();
		USDMActivitiesReader reader = new USDMActivitiesReader(new File("D:\\CDISC_Standards\\USDM2DefineXML\\NCT01797120-latest.json"));
		//reader.setDefineXMLFile(new File("D:\\temp\\NCT01797120-latest_define.xml"));
		reader.retrieveUSDMInformation();
	}

	

}
