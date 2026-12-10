package com.xml4pharma.usdmdefinexml.define;

import java.util.ArrayList;
import java.util.List;
import org.apache.log4j.Logger;

import com.xml4pharma.usdmdefinexml.utils.Properties;

/** Represents a define.xml Codelist, usually a subset codelist.
 * Has a method to generate the XML */


public class CodeList {
	
	static Logger logger = Logger.getLogger("MYLOGGER");
	
	private String submissionValue;  // the original CDISC CodeList name, like, "VSRESU" which is used for both VSORRESU and VSSTRESU
	private String codeListName;  // 2026-09-24: the name of the variable for which the codelist is for, can be extended
	private String codeListOID;
	private String codeListNCICode;
	// case that codelist only contains a single item, usually coming from "assignedTerm"
	private String singleEnumeratedItem = null; 
	private String singleEnumeratedItemNCICode = null;
	//private List<String> allowedValues = null;
	private ArrayList<CodeListItem> codeListItemList = new ArrayList<CodeListItem>();
	private Properties props;
	// 2026-11-20
	private boolean isValueListCodeList = false;
	private ArrayList<String> forVariableNames = new ArrayList<String>();
	private ArrayList<String> useCaseValueList = new ArrayList<String>();
	
	/** Constructor for a single enumerated item, usually coming from "assignedTerm"  */
	public CodeList(String submissionValue, String codeListName, String codeListOID, String codeListNCICode, String singleEnumeratedItem, String singleEnumeratedItemNCICode) {
		this.submissionValue = submissionValue;
		this.codeListOID = codeListOID;
		this.codeListNCICode = codeListNCICode;
		this.codeListName = codeListName;
		this.singleEnumeratedItem = singleEnumeratedItem;
		this.singleEnumeratedItemNCICode = singleEnumeratedItemNCICode;
		// 2026-10-13: for the item, make it a CodeListItem
		CodeListItem cli = new CodeListItem(singleEnumeratedItem, singleEnumeratedItemNCICode);
		codeListItemList.add(cli);
		
		props = Properties.getInstance();
	}
	
	/** Constructor for a List of values without NCI code for these */
	public CodeList(String submissionValue, String codeListName, String codeListOID, String codeListNCICode, List<String> allowedValues) {
		this.submissionValue = submissionValue;
		this.codeListOID = codeListOID;
		this.codeListNCICode = codeListNCICode;
		// P.S. In this case, we do NOT get NCI codes for the allowed values
		//this.allowedValues = allowedValues;
		// Correction/addition 2026-10-13
		for(String s : allowedValues) {
			CodeListItem cli = new CodeListItem(s,null);
			codeListItemList.add(cli);
		}
		this.codeListName = codeListName;
		props = Properties.getInstance();
	}
	
	// 2026-10-13
	/** Add new values to the existing codeList */
	public void addNewValues(List<String> allowedNewValues) {
		for(String newValue : allowedNewValues) {
			//if(allowedValues.contains(newValue) == false) allowedValues.add(newValue);
			// Correction/addition 2026-10-13
			boolean isExistingCodeListItem = false;
			for(CodeListItem cli : codeListItemList) {
				if(cli.getCodedValue().equals(newValue)) { 
					// the value is already in the CodeList
					isExistingCodeListItem = true;
					break;
				}
			}
			if(isExistingCodeListItem == false) {
				// It is a new value - add it
				CodeListItem cli = new CodeListItem(newValue, null);
				codeListItemList.add(cli);
			}
		}
	}
	
	/** Adds a new single value to the codelist */
	// TODO? Case that the value has an NCI code
	/** Adds a single value without NCI code  */
	public void addNewSingleValue(String singleValue) {
		//if(allowedValues.contains(singleValue) == false) allowedValues.add(singleValue);
		// Correction/addition 2026-10-13
		boolean isExistingCodeListItem = false;
		for(CodeListItem cli : codeListItemList) {
			logger.debug("CodeList with OID = " + codeListOID + " - singleValue = " + singleValue + " - cli.getCodedValue() = " + cli.getCodedValue());
			if(cli.getCodedValue().equals(singleValue)) {
				isExistingCodeListItem = true;
			}
		}
		if(isExistingCodeListItem == false) {
			CodeListItem cli = new CodeListItem(singleValue, null);
			codeListItemList.add(cli);
		}
	}
	
	/** Adds a single value that has an NCI code  */
	public void addNewSingleValue(String singleValue, String nciCode) {
		//if(allowedValues.contains(singleValue) == false) allowedValues.add(singleValue);
		// Correction/addition 2026-10-13
		boolean isExistingCodeListItem = false;
		for(CodeListItem cli : codeListItemList) {
			if(cli.getCodedValue().equals(singleValue)) {
				isExistingCodeListItem = true;
			}
		}
		if(isExistingCodeListItem == false) {
			CodeListItem cli = new CodeListItem(singleValue, nciCode);
			codeListItemList.add(cli);
		}
	}
	
	// Replacement 2026-10-13
	public String toXML() {
		String xml = "";
		xml += "<CodeList OID=\"" + codeListOID + "\" Name=\"" + codeListName + "\" DataType=\"text\" " 
				+ "def:StandardOID=\"" + props.getCtStandardPrefix() + props.getSdtmctVersion() + "\" >";
		// add the items
		for(CodeListItem cli : codeListItemList) {
			xml += "\n<EnumeratedItem CodedValue=\"" + cli.getCodedValue() + "\">";
			if(cli.getNciCode() != null) {
				xml += "\n<Alias Context=\"nci:ExtCodeID\" Value=\"" + cli.getNciCode() + "\"/>";
			}
			xml += "\n</EnumeratedItem>";
		}
		// add the closing tag and return the result
		xml += "\n</CodeList>";
		return xml;
	}
	
	/* public String toXML() {
		String xml = "";
		// TODO? Non-Standard CodeLists (e.g. Sponsor-defined), but I don't think they can appear in Dataset Specializations
		//logger.info("singleEnumeratedItem = " + singleEnumeratedItem);
		if(singleEnumeratedItem != null) {
			xml += "<CodeList OID=\"" + codeListOID + "\" Name=\"" + codeListName + "\" DataType=\"text\" " 
					+ "def:StandardOID=\"" + props.getCtStandardPrefix() + props.getSdtmctVersion() + "\" >"
					+ "\n";  // TODO: def:StandardOID
			xml += "<EnumeratedItem CodedValue=\"" + singleEnumeratedItem + "\">" + "\n";
			if(singleEnumeratedItemNCICode != null) {
				xml += "<Alias Context=\"nci:ExtCodeID\" Value=\"" + singleEnumeratedItemNCICode + "\"/>" + "\n";
			}
			xml += "</EnumeratedItem>" + "\n";
			if(codeListNCICode != null) {
				xml += "<Alias Context=\"nci:ExtCodeID\" Value=\"" + codeListNCICode + "\"/>" + "\n";
			}
			xml += "</CodeList>";
		} else if (allowedValues != null) {
			xml += "<CodeList OID=\"" + codeListOID + "\" Name=\"" + codeListName + "\" DataType=\"text\">" + "\n";  // TODO: def:StandardOID
			for(String allowedValue : allowedValues) {
				xml += "<EnumeratedItem CodedValue=\"" + allowedValue + "\"/>" + "\n";
			}
			if(codeListNCICode != null) {
				xml += "<Alias Context=\"nci:ExtCodeID\" Value=\"" + codeListNCICode + "\"/>" + "\n";
			}
			xml += "</CodeList>";
		}
		
		return xml;
	} */

	/** Returns the OID of this CodeList */
	public String getCodeListOID() {
		return codeListOID;
	}

	/** Returns the codelist name  */
	public String getCodeListName() {
		return codeListName;
	}

	/** Sets the codelist name  */
	public void setCodeListName(String codeListName) {
		this.codeListName = codeListName;
	}
	
	/** Checks whether another codelist is essentially identically, 
	 * when yes, returns the OID of the already existing codelist */
	//public boolean isIdenticalCodeList(CodeList otherCodeList) {
	public String isIdenticalCodeList(CodeList otherCodeList) {
		logger.debug("Comparing CodeList with OID = " + codeListOID + " with CodeList with OID = " + otherCodeList.getCodeListOID());
		// No check for the codelist OID or Name are made, as these will usually be different
		// codelist NCI codes must be identical
		if(codeListNCICode != null && otherCodeList.getCodeListNCICode() != null 
				&& codeListNCICode.equals(otherCodeList.getCodeListNCICode()) == false) {
			logger.debug("Failing on CodeList NCI code: this = '" + codeListNCICode + "' - other = '" + otherCodeList.getCodeListNCICode() + "'");
			//return false;
			return null;
		}
		// case of single enumerated item
		if(singleEnumeratedItem != null && otherCodeList.getSingleEnumeratedItem() != null 
				&& singleEnumeratedItem.equals(getSingleEnumeratedItem()) == false) {
			logger.debug("Failing on single item: this = " + singleEnumeratedItem + " - other = " + otherCodeList.getSingleEnumeratedItem());
			//return false;
			return null;
		}
		// when more than one enumerated item, lengths of both arrays must be identical
		if(codeListItemList != null && otherCodeList.getCodeListItemList() != null 
				&& codeListItemList.size() != otherCodeList.getCodeListItemList().size()) {
			logger.debug("Failing on CodeList size: this = " + codeListItemList.size() + " - other = " + otherCodeList.getCodeListItemList().size());
			//return false;
			return null;
		}
		// content of both codelists must be the same 
		// as we already checked for the length, we can just check that each item in the other codelist
		// is also in the current codelist
		if(codeListItemList != null && otherCodeList.getCodeListItemList() != null) {
			// first make a list of all enumerated item values in the other codelist
			ArrayList<String> otherCodeListItemValues = new ArrayList<String>();
			for(int i=0; i<otherCodeList.getCodeListItemList().size(); i++) {
				CodeListItem otherCodeListItem = otherCodeList.getCodeListItemList().get(i);
				String otherCodeListItemValue = otherCodeListItem.getCodedValue();
				otherCodeListItemValues.add(otherCodeListItemValue);
			}
			logger.debug("otherCodeListItemValues = " + otherCodeListItemValues);
			// and then compare with the current values
			for(CodeListItem cl : codeListItemList) {
				String codelistItemValue = cl.getCodedValue();
				if(otherCodeListItemValues.contains(codelistItemValue) == false) {
					logger.debug("Failing on value = " + codelistItemValue + " is not found in otherCodeListItemValues = " + otherCodeListItemValues);
					//return false;
					return null;
				}
			}
		}
		// looks as this is an identical codelist
		//return true;
		return codeListOID;
	}

	/** Returns the codelist NCI code */
	public String getCodeListNCICode() {
		return codeListNCICode;
	}

	/** Returns the single enumerated item when there is only one, otherwise null */
	public String getSingleEnumeratedItem() {
		return singleEnumeratedItem;
	}
	
	/** Returns the single enumerated item NCI code when there is only one, otherwise null */
	public String getSingleEnumeratedItemNCICode() {
		return singleEnumeratedItemNCICode;
	}

	/** Returns the list of enumerated items when there is more than one, otherwise null */
	public ArrayList<CodeListItem> getCodeListItemList() {
		return codeListItemList;
	}
	
	/** Adds a variable name for which the CodeList is used, avoiding duplicates */
	public void addForVariableName(String variableName) {
		if(forVariableNames.contains(variableName) == false) {
			forVariableNames.add(variableName);
		}
	}
	
	/** Adds a use case value (e.g. "DIABP") for ValueList codelists */
	public void addUseCaseValue(String useCaseValue) {
		if(useCaseValueList.contains(useCaseValue) == false) {
			useCaseValueList.add(useCaseValue);
		}
	}
	
	/** Recreates the CodeList Name from the variables it is used for and the use cases */
	public void recreateCodeListName() {
		codeListName = "Subset CodeList of CodeList " + submissionValue;
		// list for which the codelist applies
		if(forVariableNames.size() > 1) {
			codeListName += " for variables ";
			for(String s : forVariableNames) codeListName += s + ", ";
		} else {
			codeListName += " for variable " + forVariableNames.get(0);
		}
		// list the use cases for which the codelist applies
		if(useCaseValueList.size() > 1) {
			codeListName += " for use cases ";
			for(String s : useCaseValueList) codeListName += "'" + s + "' ";  // TODO? add comma?
		}
		
		// in case of a "ValueList" codelist, say so
		if(isValueListCodeList == true) codeListName = "ValueList " + codeListName;
	}

}
