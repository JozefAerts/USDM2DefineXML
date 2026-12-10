package com.xml4pharma.usdmdefinexml.define;

/** Simple class to generate CodeList OID and Name from the provided information */

public class CodeListOIDNameGenerator {
	
	private String codeListOID;
	private String codeListName;
	
	// TODO? More "Exceptions" as an ArrayList ???
	
	public CodeListOIDNameGenerator(String codeListShortName, String variableName, String specializationId) {
		if(codeListShortName.equals("PROTMLST")) {  // TEMPORARY 2026-10-13: exception DSDECOD/PROTMLST for which there are several separate specializations
			codeListOID = "CL." + codeListShortName + "." + variableName ;
			codeListName = "Subset CodeList of CodeList " + codeListShortName + " for variable " + variableName;
		} else {
			codeListOID = "CL." + codeListShortName + "." + variableName + "." + specializationId;
			codeListName = "Subset CodeList of CodeList " + codeListShortName + " for variable " + variableName + " for use case '" + specializationId + "'";
		}
	}

	// Getters
	
	public String getCodeListOID() {
		return codeListOID;
	}

	public String getCodeListName() {
		return codeListName;
	}
	

}
