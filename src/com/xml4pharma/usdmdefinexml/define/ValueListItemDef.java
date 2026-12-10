package com.xml4pharma.usdmdefinexml.define;

/** A class representing a define.xml ValueList-ItemDef.
 * Comes with a method to transform to XML */
public class ValueListItemDef {
	
	private String itemDefOID;
	private String itemDefName;
	private String description;  // probably not to be used
	private String dataType;
	private Integer length;
	private Integer significantDigits;
	private String defDisplayFormat;
	private String originType;
	private String originSource;
	private String codeListOID;
	
	/** Constructor */
	public ValueListItemDef(String itemDefOID, String itemDefName, String dataType, Integer length, Integer significantDigits,
			String defDisplayFormat, String originType, String originSource, String codeListOID ) {
		this.itemDefOID = itemDefOID;
		this.itemDefName = itemDefName;
		this.dataType = dataType;
		this.length = length;
		this.significantDigits = significantDigits;
		this.defDisplayFormat = defDisplayFormat;
		this.originType = originType;
		this.originSource = originSource;
		this.codeListOID = codeListOID;
	}
	
	public String toXML() {
		String xml = "<ItemDef ";
		xml += "OID=\"" + itemDefOID + "\" ";
		xml += "Name=\"" + itemDefName + "\" ";
		xml += "DataType=\"" + dataType + "\" ";
		if(length != null) xml += "Length=\"" + length.toString() + "\" ";
		if(significantDigits != null) xml += "SignificantDigits=\"" + significantDigits.toString() + "\" ";
		if(defDisplayFormat != null) xml += "def:DisplayFormat=\"" + defDisplayFormat + "\" ";
		xml += ">";
		// child elements
		if(codeListOID != null) {
			xml += "\n<CodeListRef CodeListOID=\"" + codeListOID + "\" />";
		}
		if(originType != null) {
			xml += "\n<def:Origin Type=\"" + originType + "\" ";
			if(originSource != null) xml += "Source=\"" + originSource + "\"";
			xml += "/>";
		}
		// close the ItemDef element
		xml += "\n</ItemDef>";
		// 
		return xml;
	}
	

}
