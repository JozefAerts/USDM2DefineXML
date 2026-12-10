package com.xml4pharma.usdmdefinexml.define;

public class CodeListItem {
	
	private String codedValue;
	private String nciCode;
	
	/** Constructor */
	public CodeListItem(String codedValue, String nciCode) {
		this.codedValue = codedValue;
		this.nciCode = nciCode;
	}
	
	// Getters
	public String getCodedValue() {
		return codedValue;
	}
	public String getNciCode() {
		return nciCode;
	}
	
	

}
