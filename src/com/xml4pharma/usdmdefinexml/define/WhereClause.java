package com.xml4pharma.usdmdefinexml.define;

import java.util.ArrayList;

import org.apache.log4j.Logger;

/** A simple class representing a WhereClause, 
 * with a method to generate the corresponding XML element WhereClauseDef */
public class WhereClause {
	
	static Logger logger = Logger.getLogger("MYLOGGER");
	
	private String whereClauseOID;
	private String rangeCheckDefItemOID;  // TODO: there can be more than 1 when there is more than one RangeCheck
	private String comparator;  // can e.g. be "EQ", "IN", ...
	private ArrayList<String> checkValues;
	
	/** Constructor */
	public WhereClause(String whereClauseOID, String rangeCheckDefItemOID, String comparator, ArrayList<String> checkValues) {
		this.whereClauseOID = whereClauseOID;
		this.rangeCheckDefItemOID = rangeCheckDefItemOID;
		this.comparator = comparator;
		this.checkValues = checkValues;
	}
	
	/** generate the XML snippet for the WhereClause  */
	public String toXML() {
		String xml = "<def:WhereClauseDef OID=\"" + whereClauseOID + "\">" + "\n";
		// TODO: there is more than 1 rangeCheck
		// SoftHard is ALWAYS "Soft"
		xml += "<RangeCheck SoftHard=\"Soft\" def:ItemOID=\"" + rangeCheckDefItemOID + "\" Comparator=\"" + comparator + "\">" + "\n";
		for(String s : checkValues) {
			xml += "<CheckValue>" + s + "</CheckValue>" + "\n";
		}
		xml += "</RangeCheck>" + "\n";
		xml += "</def:WhereClauseDef>";		
		return xml;
	}
	
	/** checks whether another WhereClause has the same content.
	 * So NOT based on OID */
	public boolean equals(WhereClause otherWhereClause) {
		boolean isIdenticalWhereClause = false;
		if(rangeCheckDefItemOID.equals(otherWhereClause.getRangeCheckDefItemOID())
				&& comparator.equals(otherWhereClause.getComparator())) {
			// we also need to compare the (number) of checkvalues
			if(checkValues.size() != otherWhereClause.getCheckValues().size()) return false;
			// each checkValue must also be found in the other WhereClause
			for(String s : checkValues) {
				logger.info("comparing single CheckValue = " + s + " with list of earlier checkValue = " + otherWhereClause.getCheckValues());
				if(otherWhereClause.getCheckValues().contains(s) == false) return false;
			}
			isIdenticalWhereClause = true;
		} else {
			isIdenticalWhereClause = false;
		}
		return isIdenticalWhereClause;
	}

	
	// Getters
	
	public String getWhereClauseOID() {
		return whereClauseOID;
	}

	public String getRangeCheckDefItemOID() {
		return rangeCheckDefItemOID;
	}

	public String getComparator() {
		return comparator;
	}

	public ArrayList<String> getCheckValues() {
		return checkValues;
	}

}
