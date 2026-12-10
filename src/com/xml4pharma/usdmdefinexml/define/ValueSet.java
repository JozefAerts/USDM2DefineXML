package com.xml4pharma.usdmdefinexml.define;

//import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.jayway.jsonpath.JsonPath;
import com.xml4pharma.usdm2definexml.cdisclibrary.BasicCDISCLibraryClient;
import com.xml4pharma.usdmdefinexml.utils.Properties;

/** A ValueSet is a set of data representing a ValueLevel Metadata, 
 * which is retrieved from a Dataset Specialization . 
 * A Biomedical Concept can have one or more Dataset Specialization, so also one or more ValueSets.
 * At the end of the process, this valueSet will be transformed to define.xml elements */
public class ValueSet {
	
	static Logger logger = Logger.getLogger("MYLOGGER");
	private Properties props;
	
	// The Dataset Specialization as a JSON string
	private String sdtmSpecializationJson;
	// JSONPath
	private String jsonPath;
	// major properties we do need to generate the ValueLevel Metadata (we won't need everything)
	private String specializationId;
	private String shortName;
	private String sdtmDomain;
	private String sourceBaseForOID;
	private ArrayList<WhereClause> whereClausesOverall;
	private HashMap<String,String> whereClauseReplacementMap;  // 2026-10-02
	
	//
	BasicCDISCLibraryClient client = new BasicCDISCLibraryClient();
	
	// getting all WhereClauses, ValueList-ItemDefs, (subset) CodeLists
	// REMARK that we still need to assemble the ValueListDefs/ItemRefs itself from the combinations
	// private ArrayList<WhereClause> whereClauses = new ArrayList<WhereClause>(); // will be restarted each time
	private ArrayList<ValueListItemDef> valueListItemDefs = new ArrayList<ValueListItemDef>();
	//private ArrayList<CodeList> valueListCodeLists = new ArrayList<CodeList>();
	private ArrayList<CodeList> valueListCodeListsOverall;  // 2026-10-13
	private ArrayList<String> distinctSDTMDomains = new ArrayList<String>();
	private ArrayList<String> distinctVariablesForValueList = new ArrayList<String>();
	private HashMap<String,String> sdtmDomainDefClassMap;
	private HashMap<String,TestCDTestCodeList> testcdTestCodeListMap; 
	private HashMap<String, ArrayList<String>> valueListCases;  // 2026-09-23
	
	
	public ValueSet(String sdtmSpecializationJson) {
		this.sdtmSpecializationJson = sdtmSpecializationJson;
		logger.info("Starting class ValueSet");
		logger.info("Class ValueSet received DSS JSON = " + sdtmSpecializationJson);
		props = Properties.getInstance();
	}
	
	// TODO: rename this later
	public void treatDatasetSpecialization() {  
		logger.info("Treating SDTM Dataset Specialization JSON = \n" + sdtmSpecializationJson);
		logger.info("=====");
		jsonPath = "$.datasetSpecializationId";
		specializationId = (String)JsonPath.read(sdtmSpecializationJson, jsonPath);
		jsonPath = "$.shortName";
		shortName = (String)JsonPath.read(sdtmSpecializationJson, jsonPath);
		jsonPath = "$.domain";
		sdtmDomain = (String)JsonPath.read(sdtmSpecializationJson, jsonPath);
		if(distinctSDTMDomains.contains(sdtmDomain) == false) {
			distinctSDTMDomains.add(sdtmDomain);
			// we also need the SDTM class
			if(sdtmDomainDefClassMap.get(sdtmDomain) == null) {
				String sdtmClass = getSDTMClass(sdtmDomain);
				if(sdtmClass != null) {
					// we need to translate "Special-Purpose" into SPECIAL PURPOSE
					sdtmClass = sdtmClass.replace("-", " ");
					sdtmClass = sdtmClass.toUpperCase();
					sdtmDomainDefClassMap.put(sdtmDomain, sdtmClass);
				} else {
					logger.info("We do already have the SDTM class for the domain = " + sdtmDomain);
				}
			}
		}
		jsonPath = "$.source";
		sourceBaseForOID = (String)JsonPath.read(sdtmSpecializationJson, jsonPath);
		logger.info("specializationId = " + specializationId + " - shortName = " + shortName + " - sdtmDomain = " + sdtmDomain);
		logger.info("baseForOID = " + sourceBaseForOID);
		// get the variables
		List<Object> variables = null;
		jsonPath = "$.variables";
		try {
			variables = JsonPath.read(sdtmSpecializationJson, jsonPath);
			// System.out.println("activities = " + activities);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		if(variables != null) { 
			int counter = 0;  // 2026-09-24
			String selectionVariable = null;
			String assignedTermFirstVariable = null;
			String comparator = null;
			for (Object variable : variables) {
			    Map<String, Object> variableMap = (Map<String, Object>) variable;
			    String variableName = (String) variableMap.get("name");
			    logger.info("variableName = " + variableName);
			    // The "role" is important, as in most case, in the WhereClause
			    // the dependency will be on the topic variable (--TESTCD, --TERM, --TRT)
			    String role = (String) variableMap.get("role");
			    String dataType = (String) variableMap.get("dataType");
			    if(dataType == null) dataType = "text";  // 2026-09-24
			    Integer length = (Integer) variableMap.get("length");
			    Integer significantDigits = (Integer) variableMap.get("significantDigits");
			    String format = (String) variableMap.get("format");
			    String originType = (String) variableMap.get("originType");
			    String originSource = (String) variableMap.get("originSource");
			    
			    // we will use those entries that have: vlmTarget=true
			    // or have "valueList"
			    Boolean isVlmTarget = (Boolean) variableMap.get("vlmTarget");  // can be null though
			    List<String> valueList = (List<String>) variableMap.get("valueList");
			    logger.info("isVlmTarget = " + isVlmTarget + " - valueList = " + valueList);
			    //
			    if(counter == 0) {
			    	// the first variable is the one that is the selector in the WhereClause
			    	// e.g. "WHERE VSTESTCD = ..."
			    	// or "WHERE DSCAT = ...
			    	selectionVariable = variableName;
			    	comparator = (String)variableMap.get("comparator");  
			    	// E.g. for MEDHISTFREE, there is nothing to compare, so we cannot use it anyway
			    	if(comparator == null || variableMap.get("assignedTerm") == null) {
			    		logger.warn("Dataset Specialization '" + specializationId + "' - there is nothing to compare - returning");
			    		return;
			    	}
			    	logger.info("class of assignedTerm = " + variableMap.get("assignedTerm").getClass());
			    	Map<String, Object> assignedTermFirstVariableMap = (Map<String, Object>) variableMap.get("assignedTerm");
			    	assignedTermFirstVariable = (String) assignedTermFirstVariableMap.get("value");
			    	logger.info("assignedTermFirstVariable = " + assignedTermFirstVariable);
			    
			    } else if(isVlmTarget != null && isVlmTarget.booleanValue() == true && valueList == null ) {
			    	// MOVED from case of "topic" variable 2026-09-23
			    	// String whereClauseOID = "WC." + sourceBaseForOID + "." + specializationId;
			    	String whereClauseOID = "WC." + variableName + "." + specializationId;  // TRYING 2026-09-23
			    	String rangeCheckDefItemOID = props.getItemOIDPrefix() + sourceBaseForOID;
			    	//String comparator = "EQ";
			    	//String comparator = (String) variableMap.get("comparator");  // we take it from the DSS JSON
			    	// TODO: check why this sometimes happens, e.g. for "ELIGMET"
			    	if(comparator == null) comparator = "EQ";
			    	ArrayList<String> checkValues = new ArrayList<String>();
			    	//checkValues.add(specializationId);
			    	checkValues.add(assignedTermFirstVariable);
			    	WhereClause wc = new WhereClause(whereClauseOID, props.getItemOIDPrefix() + selectionVariable, comparator, checkValues);
			    	//String xml = wc.toXML();
			    	//logger.info("Generated vlmTarget WhereClause = \n" + xml);
			    	logger.info("Generated vlmTarget WhereClause with OID = " + whereClauseOID);
			    	// 2026-10-02: When the WhereClause exists (based on content, NOT on OID), 
			    	// do NOT generate a new CodeList
			    	// but add a new term to the existing corresponding CodeList
			    	boolean hasOtherIdenticalWhereClause = false;
			    	logger.info("Now checking whether there already are other WhereClauses with the same content - whereClausesOverall size = " + whereClausesOverall.size());
			    	for(WhereClause otherWhereClause : whereClausesOverall) {  // 2026-10-02: we must also check WhereClauses generated in earlier ValueSets
			    		boolean isIdenticalWhereClause = wc.equals(otherWhereClause);
			    		logger.info("WhereClause with OID = " + wc.getWhereClauseOID() 
			    			+ " is equal to WhereClause with OID = " + otherWhereClause.getWhereClauseOID() + " = " + isIdenticalWhereClause);
			    		if(isIdenticalWhereClause == true) {
			    			hasOtherIdenticalWhereClause = true;
			    			whereClauseReplacementMap.put(whereClauseOID, otherWhereClause.getWhereClauseOID());  // keep a list of replacements
			    			wc = otherWhereClause; // Replace the new generated WhereClause with an indentical one to avoid duplication of whereclauses
			    			break;  // stop further searching
			    		}
			    	}
			    	if(hasOtherIdenticalWhereClause == false) {
			    		//whereClauses.add(wc);  // a really new WhereClause - add it
			    		whereClausesOverall.add(wc);
			    		logger.info("Added new WhereClause with OID = " + wc.getWhereClauseOID() + " to list - new size = " + whereClausesOverall.size());
			    	} else {
			    		logger.info("Reusing existing WhereClause with OID = " + wc.getWhereClauseOID());
			    	}
			    	// Generate a codelist from the assignedTerm (as there is no ValueList)
			    	Map<String, Object> codeListMap = (Map<String, Object>) variableMap.get("codelist");
			    	Map<String, Object> assignedTermMap = (Map<String, Object>) variableMap.get("assignedTerm");
			    	//String assignedTerm = null;
			    	String assignedTermConceptId = null;
			    	String assignedTermValue = null;
			    	if(assignedTermMap != null) {
			    		assignedTermConceptId = (String) assignedTermMap.get("conceptId");
			    		if(assignedTermConceptId == null) logger.warn("170 - assignedTermMap.assignedTermConceptId = null");
			    		assignedTermValue = (String) assignedTermMap.get("value");
			    	}
			    	String codeListNCICode = null;
			    	String codeListSubmissionValue = null;
			    	String codeListOID = null;
			    	if(codeListMap != null && assignedTermValue != null) {  // 2026-10-15: added null check on assignedTermValue
			    		// 2026-10-13: make generation of OID a reusable method, as also further we have identical code
			    		codeListNCICode = (String) codeListMap.get("conceptId");  // NCI code of the CodeList (not of the entry)
			    		if(codeListNCICode == null) logger.warn("195 - codeListMap - codeListNCICode = null");
			    		codeListSubmissionValue = (String) codeListMap.get("submissionValue");
			    		//codeListOID = "CL." + codeListSubmissionValue + "." + specializationId;
			    		// codeListOID = "CL." + codeListSubmissionValue + "." + variableName + "." + specializationId;
			    		/* String codeListName = "";
			    		if(codeListSubmissionValue.equals("PROTMLST")) {  // TEMPORARY 2026-10-13: exception DSDECOD/PROTMLST for which there are several separate specializations
			    			codeListOID = "CL." + codeListSubmissionValue + "." + variableName ;
			    			codeListName = "Subset CodeList of CodeList " + codeListSubmissionValue + " for variable " + variableName;
			    		} else {
			    			codeListOID = "CL." + codeListSubmissionValue + "." + variableName + "." + specializationId;
			    			codeListName = "Subset CodeList of CodeList " + codeListSubmissionValue + " for variable " + variableName + " for case '" + specializationId + "'";
			    		}*/
			    		CodeListOIDNameGenerator gen = new CodeListOIDNameGenerator(codeListSubmissionValue, variableName, specializationId);
			    		logger.debug("Generating new codelist from codeListSubmissionValue " + codeListSubmissionValue + " - variableName" + variableName + " - specializationId = " + specializationId);
			    		codeListOID = gen.getCodeListOID();
			    		logger.debug("Checking CodeListOID = " + codeListOID + " - assignedTermValue = " + assignedTermValue);
			    		String codeListName = gen.getCodeListName();
			    		// 2026-11-20 as this is a "ValueList" codelist (subset), add "ValueList" to the name
			    		codeListName = "ValueList " + codeListName;
			    		boolean isExistingCodeList = false;
			    		logger.debug("# of CodeLists sofar = " + valueListCodeListsOverall.size());
			    		for(CodeList cl : valueListCodeListsOverall) {
			    			logger.debug("Comparing (new) CodeListOID = " + codeListOID + " with (existing) codeListOID = " + cl.getCodeListOID());
			    			if(cl.getCodeListOID().equals(codeListOID)) {
			    				//cl.addNewValues(valueList);
			    				cl.addNewSingleValue(assignedTermValue);
			    				isExistingCodeList = true;
			    				break;
			    			}
			    		}
			    		logger.debug("CodeListOID = " + codeListOID + " - isExistingCodeList " + isExistingCodeList);
			    		if(isExistingCodeList == false) {
			    			// logger.info("Will also generate a subset CodeList from a valueList with OID = " + codeListOID + " and values = " + valueList);
			    			logger.info("Will also generate a subset CodeList from a valueList with OID = " + codeListOID + " and single value = " + assignedTermValue);
			    			ArrayList<String> singleValueList = new ArrayList<String>();
			    			singleValueList.add(assignedTermValue);
			    			// the list of values does NOT have NCI codes
			    			CodeList cl = new CodeList(codeListSubmissionValue, codeListName, codeListOID, codeListNCICode, singleValueList);
			    			cl.addForVariableName(variableName);  // 2026-11-20
			    			cl.addUseCaseValue(specializationId);
			    			logger.info("Generated codelist = \n" + cl.toXML());
			    			// 2026-11-10: TESTING
			    			boolean hasExistingIdenticalCodeList = false;
			    			String sameCodeListOID = null;
			    			for(CodeList otherCodeList : valueListCodeListsOverall) {
			    				//boolean isSameCodeList = otherCodeList.isIdenticalCodeList(cl);
			    				sameCodeListOID = otherCodeList.isIdenticalCodeList(cl);
			    				//logger.debug("CodeList with OID = " + codeListOID + " is identical with CodeList with OID = " + otherCodeList.getCodeListOID() +  " = " + isSameCodeList);
			    				if(sameCodeListOID != null) {
			    					logger.debug("For ValueList ItemDef, replacing CodeList with OID = " + codeListOID + " by existing same CodeList with OID = " + sameCodeListOID);
			    					hasExistingIdenticalCodeList = true;
			    					codeListOID = sameCodeListOID;
			    					// extend the title of the codelist, as is an extra use case
			    					addUseCaseToCodeList(codeListOID,specializationId);  
			    					// do not search any further
			    					break;  
			    				}
			    			}
			    			// valueListCodeListsOverall.add(cl);
			    			if(hasExistingIdenticalCodeList == false) {
			    				valueListCodeListsOverall.add(cl);
			    			} 
			    		}
			    	}
			    	// set up the VLM-ItemDef
			    	String itemOID = props.getItemOIDPrefix() + variableName + "." + specializationId;
			    	// REMARK that the Dataset Specialization does NOT contain the variable label!
			    	logger.info("209 - Will now generate a VLM-ItemDef with OID = " + itemOID);
			    	ValueListItemDef itemDef = new ValueListItemDef(itemOID, specializationId, dataType, length, significantDigits, format, originType, originSource, codeListOID);
			    	logger.info("ValueList-ItemDef = \n" + itemDef.toXML());
			    	valueListItemDefs.add(itemDef);
			    	if(distinctVariablesForValueList.contains(variableName) == false) distinctVariablesForValueList.add(variableName);
			    	// 2026-09-23
			    	logger.info("VLM specializationId = " + specializationId + " - name = " + variableName);
			    	createValueListCase(variableName, specializationId);
			    } else if(valueList != null) {
			    	// MOVED from case of "topic" variable 2026-09-23
			    	// String whereClauseOID = "WC." + sourceBaseForOID + "." + specializationId;
			    	String whereClauseOID = "WC." + variableName + "." + specializationId;  // TRYING 2026-09-23
			    	String rangeCheckDefItemOID = props.getItemOIDPrefix() + sourceBaseForOID;
			    	//String comparator = "EQ";
			    	//String comparator = (String) variableMap.get("comparator");  // we take it from the DSS JSON
			    	// TODO: check why this sometimes happens, e.g. for "ELIGMET"
			    	if(comparator == null) comparator = "EQ";
			    	ArrayList<String> checkValues = new ArrayList<String>();
			    	checkValues.add(specializationId);
			    	WhereClause wc = new WhereClause(whereClauseOID, props.getItemOIDPrefix() + selectionVariable, comparator, checkValues);
			    	//String xml = wc.toXML();
			    	//logger.info("Generated non-VLM-target WhereClause = \n" + xml);
			    	logger.info("Generated non-VLM-target WhereClause with OID = " + whereClauseOID);
			    	boolean hasOtherIdenticalWhereClause = false;
			    	for(WhereClause otherWhereClause : whereClausesOverall) {  // 2026-10-02: we must also check WhereClauses generated in earlier ValueSets
			    		boolean isIdenticalWhereClause = wc.equals(otherWhereClause);
			    		logger.info("WhereClause with OID = " + wc.getWhereClauseOID() 
			    			+ " is equal to WhereClause with OID = " + otherWhereClause.getWhereClauseOID() + " = " + isIdenticalWhereClause);
			    		if(isIdenticalWhereClause == true) {
			    			hasOtherIdenticalWhereClause = true;
			    			whereClauseReplacementMap.put(whereClauseOID, otherWhereClause.getWhereClauseOID());  // keep a list of replacements
			    			wc = otherWhereClause; // to avoid duplication of whereclauses
			    			break;  // stop further searching
			    		}
			    	}
			    	// if(hasOtherIdenticalWhereClause == false) whereClauses.add(wc);  // a really new WhereClause - add it
			    	if(hasOtherIdenticalWhereClause == false) {
			    		//whereClauses.add(wc);  // a really new WhereClause - add it
			    		whereClausesOverall.add(wc);
			    		logger.info("Added new WhereClause with OID = " + wc.getWhereClauseOID() + " to list - new size = " + whereClausesOverall.size());
			    	} else {
			    		logger.info("Reusing existing WhereClause with OID = " + wc.getWhereClauseOID());
			    	}
			    	// END of MOVE 2026-09-23
			    	Map<String, Object> codeListMap = (Map<String, Object>) variableMap.get("codelist");
			    	Map<String, Object> valueListMap = (Map<String, Object>) variableMap.get("valuelist");  // 2026-09-24
			    	logger.info("codeListMap = " + codeListMap);
			    	logger.info("valueList = " + valueList);
			    	logger.info("valueListMap = " + valueListMap);
			    	String codeListOID = null;
			    	if(codeListMap != null) {
			    		String codeListNCICode = (String) codeListMap.get("conceptId");
			    		if(codeListNCICode == null) logger.warn("269 - codeListMap - codeListMap = null");
			    		String codeListSubmissionValue = (String) codeListMap.get("submissionValue");
			    		// codeListOID = "CL." + codeListSubmissionValue + "." + specializationId;
			    		CodeListOIDNameGenerator gen = new CodeListOIDNameGenerator(codeListSubmissionValue, variableName, specializationId);
			    		logger.debug("Generating new codelist from codeListSubmissionValue " + codeListSubmissionValue + " - variableName" + variableName + " - specializationId = " + specializationId);
			    		codeListOID = gen.getCodeListOID();
			    		logger.debug("Generated CodeListOID = " + codeListOID);
			    		String codeListName = gen.getCodeListName();
			    		// 2026-11-20 as this is a "ValueList" codelist (subset), add "ValueList" to the name
			    		codeListName = "ValueList " + codeListName;
			    		boolean isExistingCodeList = false;
			    		for(CodeList cl : valueListCodeListsOverall) {
			    			logger.debug("Comparing (new) CodeListOID = " + codeListOID + " with (existing) codeListOID = " + cl.getCodeListOID());
			    			if(cl.getCodeListOID().equals(codeListOID)) {
			    				cl.addNewValues(valueList);
			    				isExistingCodeList = true;
			    				break;
			    			}
			    		}
			    		if(isExistingCodeList == false) {
			    			logger.info("Will also generate a subset CodeList from a valueList with OID = " + codeListOID + " and values = " + valueList);
			    			CodeList cl = new CodeList(codeListSubmissionValue, codeListName, codeListOID, codeListNCICode, valueList);
			    			cl.addForVariableName(variableName);  // 2026-11-20
			    			cl.addUseCaseValue(specializationId);
			    			logger.info("Generated codelist = \n" + cl.toXML());
			    			valueListCodeListsOverall.add(cl);
			    		}
			    	} else if(valueList.size() > 0) {  // Addition 2026-09-24 for "External" codelists
			    		codeListOID = "CL." + variableName + "." + specializationId;
			    		String codeListName = "Subset CodeList of CodeList " + " for variable " + variableName + " for use case '" + specializationId + "'";
			    		logger.info("Will also generate a subset CodeList from a valueList with OID = " + codeListOID);
			    		CodeList cl = new CodeList(variableName, codeListName, codeListOID, null, valueList);
			    		logger.info("Generated non-CDISC subset codelist = \n" + cl.toXML());
			    		valueListCodeListsOverall.add(cl);
			    	}
			    	String itemOID = props.getItemOIDPrefix() + variableName + "." + specializationId;
			    	// REMARK that the Dataset Specialization does NOT contain the variable label!
			    	logger.info("279 - Will now generate a VLM-ItemDef with OID = " + itemOID + " - codeListOID = " + codeListOID);
			    	ValueListItemDef itemDef = new ValueListItemDef(itemOID, specializationId, dataType, length, significantDigits, format, originType, originSource, codeListOID);
			    	logger.info("ValueList-ItemDef = \n" + itemDef.toXML());
			    	valueListItemDefs.add(itemDef);
			    	if(distinctVariablesForValueList.contains(variableName) == false) distinctVariablesForValueList.add(variableName);
			    	// 2026-09-23
			    	createValueListCase(variableName, specializationId);
			    }
			    counter++;  // 2026-09-24
			}
		}
		// 2026-09-21 Try to generate (subset) CodeLists for --TESTCD and --TEST
	    if(sourceBaseForOID.endsWith("TESTCD") && variables != null) {
	    	logger.info("Trying to add new (subset) codelist terms for sourceBaseForOID = " + sourceBaseForOID);
	    	for(Object variable : variables) {
	    		logger.info("variable object class = " + variable.getClass());
	    		if(variable instanceof LinkedHashMap) {
	    			LinkedHashMap<String,Object> hm = (LinkedHashMap<String,Object>)variable;
	    			String name = (String) hm.get("name");
	    			logger.info("variable name = " + name);
	    			TestCDTestCodeList ttCodeList = testcdTestCodeListMap.get(name);
	    			//TestCDTestCodeList ttCodeList = testcdTestCodeListMap.get(sourceBaseForOID);
	    			logger.info("ttCodeList = " + ttCodeList);
	    			if(ttCodeList == null) ttCodeList = new TestCDTestCodeList();  // no entry for this --TESTCD or --TEST yet
	    			logger.info("ttCodeList - # of EnumeratedItems = " + ttCodeList.getEnumeratedItems().size());
	    			// as not always present ...
	    			if(hm.get("assignedTerm") != null) {
	    				LinkedHashMap<String, String> codeListMap = (LinkedHashMap<String, String>)hm.get("assignedTerm");
	    				String conceptId = codeListMap.get("conceptId");
	    				if(conceptId == null) logger.warn("264 - codeListMap - conceptId = null");
	    				String submissionValue = codeListMap.get("value");
	    				logger.info("name = " + name + " - conceptId = " + conceptId + " - submissionValue = " + submissionValue);
	    				ttCodeList.addEnumeratedItemWithNCICode(submissionValue, conceptId);
	    				testcdTestCodeListMap.put(name, ttCodeList);  // replace the old one
	    			}
	    			// logger.info("name = " + hm.get("name").getClass());
	    			// logger.info("codelist = " + hm.get("codelist").getClass());
	    			
	    		}
	    	}
	    }
	}
	
	// Private methods
	
	// 2026-11-20
	/** Add a use-case variable name to the CodeList name, as the codelist is used for different variables */
	private void addUseCaseToCodeList(String codeListOID, String useCaseValue) {
		for(int i=0; i<valueListCodeListsOverall.size(); i++) {
			CodeList cl = valueListCodeListsOverall.get(i);
			if(cl.getCodeListOID().equals(codeListOID)) {
				//String codeListName = cl.getCodeListName();
				//codeListName += ", '" + useCaseValue + "'";
				//cl.setCodeListName(codeListName);
				cl.addUseCaseValue(useCaseValue);
				valueListCodeListsOverall.set(i, cl);  // replace
				cl.recreateCodeListName();
				break;
			}
		}
	}
	
	// 2026-09-23
	private void createValueListCase(String variableName, String specializationId) {
		ArrayList<String> specializationValues = valueListCases.get(variableName);  // get the existing list
		if(specializationValues == null) specializationValues = new ArrayList<String>();   // first entry for this variable
		specializationValues.add(specializationId);
		valueListCases.put(variableName, specializationValues); // add or re-add
	}
	
	private String getSDTMClass(String sdtmDomain) {
		String sdtmClass = null;
		String jsonPath = "$._links.parentClass.title";  // this will return an array
		String query = "/mdr/sdtmig/" + props.getSdtmigVersion() + "/datasets/" + sdtmDomain;
		String json = client.getCDISCLibraryJSON(query);
		if(json == null) return null;
		logger.info("json to get class for domain = " + json);
		sdtmClass = (String)JsonPath.read(json, jsonPath);
		System.out.println("sdtmClass = " + sdtmClass);
		return sdtmClass;
	}

	// ONLY FOR TESTING
	/* public static void main(String[] args) {
		String json = "{\"_links\":{\"parentBiomedicalConcept\":{\"href\":\"/mdr/bc/biomedicalconcepts/C25299\",\"title\":\"Diastolic Blood Pressure\",\"type\":\"Biomedical Concept\"},\"parentPackage\":{\"href\":\"/mdr/specializations/sdtm/packages/2026-05-26/datasetspecializations\",\"title\":\"SDTM Dataset Specialization Package Effective 2026-05-26\",\"type\":\"SDTM Dataset Specialization Package\"},\"self\":{\"href\":\"/mdr/specializations/sdtm/datasetspecializations/DIABP\",\"title\":\"Diastolic Blood Pressure\",\"type\":\"SDTM Dataset Specialization\"}},\"datasetSpecializationId\":\"DIABP\",\"domain\":\"VS\",\"shortName\":\"Diastolic Blood Pressure\",\"source\":\"VS.VSTESTCD\",\"sdtmigStartVersion\":\"3-2\",\"sdtmigEndVersion\":\"\",\"variables\":[{\"name\":\"VSTESTCD\",\"isNonStandard\":false,\"codelist\":{\"conceptId\":\"C66741\",\"submissionValue\":\"VSTESTCD\",\"href\":\"https://evsexplore.semantics.cancer.gov/evsexplore/concept/ncit/C66741\"},\"assignedTerm\":{\"conceptId\":\"C25299\",\"value\":\"DIABP\"},\"role\":\"Topic\",\"relationship\":{\"subject\":\"VSTESTCD\",\"linkingPhrase\":\"is the code for the value in\",\"predicateTerm\":\"IS_DECODED_BY\",\"object\":\"VSTEST\"},\"mandatoryVariable\":true,\"mandatoryValue\":true,\"originType\":\"Assigned\",\"originSource\":\"Sponsor\",\"comparator\":\"EQ\"},{\"name\":\"VSTEST\",\"isNonStandard\":false,\"codelist\":{\"conceptId\":\"C67153\",\"submissionValue\":\"VSTEST\",\"href\":\"https://evsexplore.semantics.cancer.gov/evsexplore/concept/ncit/C67153\"},\"assignedTerm\":{\"conceptId\":\"C25299\",\"value\":\"Diastolic Blood Pressure\"},\"role\":\"Qualifier\",\"relationship\":{\"subject\":\"VSTEST\",\"linkingPhrase\":\"decodes the value in\",\"predicateTerm\":\"DECODES\",\"object\":\"VSTESTCD\"},\"mandatoryVariable\":true,\"mandatoryValue\":true,\"originType\":\"Assigned\",\"originSource\":\"Sponsor\"},{\"name\":\"VSORRES\",\"dataElementConceptId\":\"C70856\",\"isNonStandard\":false,\"role\":\"Qualifier\",\"dataType\":\"integer\",\"length\":3,\"relationship\":{\"subject\":\"VSORRES\",\"linkingPhrase\":\"is the result of the test in\",\"predicateTerm\":\"IS_RESULT_OF\",\"object\":\"VSTESTCD\"},\"mandatoryVariable\":true,\"mandatoryValue\":false,\"originType\":\"Collected\",\"originSource\":\"Investigator\",\"vlmTarget\":true},{\"name\":\"VSORRESU\",\"dataElementConceptId\":\"C49669\",\"isNonStandard\":false,\"codelist\":{\"conceptId\":\"C66770\",\"submissionValue\":\"VSRESU\",\"href\":\"https://evsexplore.semantics.cancer.gov/evsexplore/concept/ncit/C66770\"},\"assignedTerm\":{\"conceptId\":\"C49670\",\"value\":\"mmHg\"},\"role\":\"Qualifier\",\"dataType\":\"text\",\"length\":20,\"relationship\":{\"subject\":\"VSORRESU\",\"linkingPhrase\":\"is the unit for the value in\",\"predicateTerm\":\"IS_UNIT_FOR\",\"object\":\"VSORRES\"},\"mandatoryVariable\":true,\"mandatoryValue\":false,\"originType\":\"Collected\",\"originSource\":\"Investigator\",\"vlmTarget\":true},{\"name\":\"VSSTRESC\",\"dataElementConceptId\":\"C70856\",\"isNonStandard\":false,\"role\":\"Qualifier\",\"dataType\":\"integer\",\"length\":3,\"relationship\":{\"subject\":\"VSSTRESC\",\"linkingPhrase\":\"is the result of the test in\",\"predicateTerm\":\"IS_RESULT_OF\",\"object\":\"VSTESTCD\"},\"mandatoryVariable\":false,\"mandatoryValue\":false,\"originType\":\"Derived\",\"originSource\":\"Sponsor\",\"vlmTarget\":true},{\"name\":\"VSSTRESN\",\"dataElementConceptId\":\"C70856\",\"isNonStandard\":false,\"role\":\"Qualifier\",\"dataType\":\"integer\",\"length\":3,\"relationship\":{\"subject\":\"VSSTRESN\",\"linkingPhrase\":\"is the result of the test in\",\"predicateTerm\":\"IS_RESULT_OF\",\"object\":\"VSTESTCD\"},\"mandatoryVariable\":false,\"mandatoryValue\":false,\"originType\":\"Derived\",\"originSource\":\"Sponsor\",\"vlmTarget\":true},{\"name\":\"VSSTRESU\",\"dataElementConceptId\":\"C49669\",\"isNonStandard\":false,\"codelist\":{\"conceptId\":\"C66770\",\"submissionValue\":\"VSRESU\",\"href\":\"https://evsexplore.semantics.cancer.gov/evsexplore/concept/ncit/C66770\"},\"assignedTerm\":{\"conceptId\":\"C49670\",\"value\":\"mmHg\"},\"role\":\"Qualifier\",\"dataType\":\"text\",\"length\":20,\"relationship\":{\"subject\":\"VSSTRESU\",\"linkingPhrase\":\"is the unit for the value in\",\"predicateTerm\":\"IS_UNIT_FOR\",\"object\":\"VSSTRESN\"},\"mandatoryVariable\":false,\"mandatoryValue\":false,\"originType\":\"Assigned\",\"originSource\":\"Sponsor\",\"vlmTarget\":true},{\"name\":\"VSPOS\",\"dataElementConceptId\":\"C62164\",\"isNonStandard\":false,\"codelist\":{\"conceptId\":\"C71148\",\"submissionValue\":\"POSITION\",\"href\":\"https://evsexplore.semantics.cancer.gov/evsexplore/concept/ncit/C71148\"},\"valueList\":[\"PRONE\",\"SEMI-RECUMBENT\",\"SITTING\",\"STANDING\",\"SUPINE\"],\"role\":\"Qualifier\",\"relationship\":{\"subject\":\"VSPOS\",\"linkingPhrase\":\"is the subject position during performance of the test in\",\"predicateTerm\":\"IS_SUBJECT_STATE_FOR\",\"object\":\"VSTESTCD\"},\"mandatoryVariable\":false,\"mandatoryValue\":false,\"comparator\":\"IN\"},{\"name\":\"VSLOC\",\"dataElementConceptId\":\"C13717\",\"isNonStandard\":false,\"codelist\":{\"conceptId\":\"C74456\",\"submissionValue\":\"LOC\",\"href\":\"https://evsexplore.semantics.cancer.gov/evsexplore/concept/ncit/C74456\"},\"valueList\":[\"BRACHIAL ARTERY\",\"CAROTID ARTERY\",\"DORSALIS PEDIS ARTERY\",\"FEMORAL ARTERY\",\"FINGER\",\"RADIAL ARTERY\"],\"role\":\"Qualifier\",\"relationship\":{\"subject\":\"VSLOC\",\"linkingPhrase\":\"specifies the anatomical location of the performance of the test in\",\"predicateTerm\":\"SPECIFIES\",\"object\":\"VSTESTCD\"},\"mandatoryVariable\":false,\"mandatoryValue\":false,\"comparator\":\"IN\"},{\"name\":\"VSLAT\",\"dataElementConceptId\":\"C25185\",\"isNonStandard\":false,\"codelist\":{\"conceptId\":\"C99073\",\"submissionValue\":\"LAT\",\"href\":\"https://evsexplore.semantics.cancer.gov/evsexplore/concept/ncit/C99073\"},\"subsetCodelist\":\"VSLAT_BP\",\"valueList\":[\"LEFT\",\"RIGHT\"],\"role\":\"Qualifier\",\"relationship\":{\"subject\":\"VSLAT\",\"linkingPhrase\":\"further specifies the anatomical location in\",\"predicateTerm\":\"SPECIFIES\",\"object\":\"VSLOC\"},\"mandatoryVariable\":false,\"mandatoryValue\":false,\"comparator\":\"IN\"},{\"name\":\"VSDTC\",\"dataElementConceptId\":\"C82515\",\"isNonStandard\":false,\"role\":\"Timing\",\"relationship\":{\"subject\":\"VSDTC\",\"linkingPhrase\":\"is the date of occurrence for\",\"predicateTerm\":\"IS_TIMING_FOR\",\"object\":\"VSTESTCD\"},\"mandatoryVariable\":true,\"mandatoryValue\":false}]}\r\n";
		ValueSet valueSet = new ValueSet(json);
		valueSet.treatDatasetSpecialization();
	} */

	/* public ArrayList<WhereClause> getWhereClauses() {
		return whereClauses;
	} */

	public ArrayList<ValueListItemDef> getValueListItemDefs() {
		return valueListItemDefs;
	}

	/* public ArrayList<CodeList> getValueListCodeLists() {
		return valueListCodeLists;
	} */

	public ArrayList<String> getDistinctSDTMDomains() {
		return distinctSDTMDomains;
	}

	public ArrayList<String> getDistinctVariablesForValueList() {
		return distinctVariablesForValueList;
	}

	public void setSdtmDomainDefClassMap(HashMap<String, String> sdtmDomainDefClassMap) {
		this.sdtmDomainDefClassMap = sdtmDomainDefClassMap;
	}

	public HashMap<String, TestCDTestCodeList> getTestcdTestCodeListMap() {
		return testcdTestCodeListMap;
	}

	public void setTestcdTestCodeListMap(HashMap<String, TestCDTestCodeList> testcdTestCodeListMap) {
		this.testcdTestCodeListMap = testcdTestCodeListMap;
	}

	public void setValueListCases(HashMap<String, ArrayList<String>> valueListCases) {
		this.valueListCases = valueListCases;
	}

	public void setWhereClausesOverall(ArrayList<WhereClause> whereClausesOverall) {
		this.whereClausesOverall = whereClausesOverall;
	}

	public void setWhereClauseReplacementMap(HashMap<String, String> whereClauseReplacementMap) {
		this.whereClauseReplacementMap = whereClauseReplacementMap;
	}

	public void setValueListCodeListsOverall(ArrayList<CodeList> valueListCodeListsOverall) {
		this.valueListCodeListsOverall = valueListCodeListsOverall;
	}

}
